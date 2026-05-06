/**
 * k6 - test obciążeniowy LingroChat
 *
 * Obszar: Wydajność (z tabeli wymagań).
 * Kryteria akceptacji:
 *   - p95 czasu odpowiedzi REST  < 500 ms
 *   - p95 czasu dostarczenia wiadomości WebSocket < 1500 ms
 *   - odsetek błędów < 1%
 *
 * Scenariusz:
 *   1. Klient widgetu inicjalizuje sesję (REST POST /api/widget/init)
 *   2. Otwiera czat (REST POST /api/widget/chat/start)
 *   3. Łączy się przez WebSocket (SockJS/STOMP) i subskrybuje /topic/chat.{id}
 *   4. Wysyła wiadomość (REST) i mierzy czas dotarcia ramki STOMP do subskrypcji
 *
 * Uwaga: /api/widget/init ma produkcyjny rate limit 20/min/IP. Podczas lokalnego
 * testu k6 cały ruch wychodzi z localhosta, dlatego symulujemy wielu klientów
 * nagłówkiem X-Forwarded-For. W realnym wdrożeniu analogiczny nagłówek powinien
 * pochodzić wyłącznie z zaufanego reverse proxy/load balancera.
 *
 * Uruchomienie:
 *   k6 run -e BASE_URL=http://localhost:8081 -e API_KEY=lc_xxx \
 *          -e VUS=50 -e DURATION=1m chat-websocket-k6.js
 *
 * Wymagania:
 *   - aplikacja LingroChat uruchomiona (np. docker-compose up)
 *   - aktywny klucz API (X-API-Key) w bazie - można wygenerować przez panel ADMIN
 */

import http from 'k6/http';
import ws from 'k6/ws';
import { check, sleep } from 'k6';
import { Trend, Rate } from 'k6/metrics';

// ---------- Konfiguracja ----------
const BASE_URL = __ENV.BASE_URL || 'http://localhost:8081';
const WS_URL = __ENV.WS_URL || (BASE_URL.replace(/^http/, 'ws') + '/ws');
const API_KEY = __ENV.API_KEY || 'lc_demo_replace_me';
const VUS = parseInt(__ENV.VUS || '20', 10);
const DURATION = __ENV.DURATION || '30s';
const ORIGIN = __ENV.ORIGIN || 'http://localhost:5173';

export const options = {
    scenarios: {
        chat_load: {
            executor: 'constant-vus',
            vus: VUS,
            duration: DURATION,
        },
    },
    thresholds: {
        http_req_duration: ['p(95)<500'],
        ws_message_delivery_ms: ['p(95)<1500'],
        ws_connect_errors: ['rate<0.01'],
        http_req_failed: ['rate<0.01'],
    },
};

const wsDelivery = new Trend('ws_message_delivery_ms', true);
const wsConnectErrors = new Rate('ws_connect_errors');

// ---------- Pomocnicze ----------
function jsonHeaders(extra) {
    return Object.assign(
        { 'Content-Type': 'application/json', 'X-API-Key': API_KEY },
        extra || {}
    );
}

function virtualClientIp() {
    // Unikalny, prywatny adres IP per iteracja, aby lokalny load test nie mierzył
    // wyłącznie blokady antyspamowej 20/min/IP na /api/widget/init.
    const thirdOctet = ((__VU - 1) % 250) + 1;
    const fourthOctet = (__ITER % 250) + 1;
    return `10.6.${thirdOctet}.${fourthOctet}`;
}

// Minimalny "STOMP over raw WS" - LingroChat używa Spring + SockJS+STOMP.
// Używamy raw endpointu /ws zarejestrowanego w WebSocketConfig bez SockJS.
function stompFrame(command, headers, body) {
    let frame = command + '\n';
    for (const k in headers) frame += `${k}:${headers[k]}\n`;
    frame += '\n' + (body || '') + '\u0000';
    return frame;
}

// ---------- Scenariusz ----------
export default function () {
    const clientIp = virtualClientIp();

    // 1) Inicjalizacja widgetu
    const initRes = http.post(
        `${BASE_URL}/api/widget/init`,
        JSON.stringify({ pageUrl: 'https://load-test.local' }),
        { headers: jsonHeaders({ Origin: ORIGIN, 'X-Forwarded-For': clientIp }) }
    );

    if (!check(initRes, { 'init 200': (r) => r.status === 200 })) {
        return;
    }
    const initBody = initRes.json();
    const customerSession = initBody.customerSessionId;

    // 2) Start sesji czatu
    const startRes = http.post(
        `${BASE_URL}/api/widget/chat/start`,
        JSON.stringify({ content: 'Wiadomość obciążeniowa', messageType: 'TEXT' }),
        { headers: jsonHeaders({ 'X-Customer-Session': customerSession, 'X-Forwarded-For': clientIp }) }
    );

    if (!check(startRes, { 'chat start 200': (r) => r.status === 200 })) {
        return;
    }
    const chatId = startRes.json('id');

    // 3) Połączenie WebSocket + subskrypcja + pomiar czasu dostarczenia wiadomości
    const wsRes = ws.connect(WS_URL, { headers: { Origin: ORIGIN, 'X-Forwarded-For': clientIp } }, (socket) => {
        let sentAt = 0;

        socket.on('open', () => {
            wsConnectErrors.add(0);
            socket.send(stompFrame('CONNECT', { 'accept-version': '1.2', host: 'localhost' }, ''));
        });

        socket.on('message', (data) => {
            if (data.startsWith('CONNECTED')) {
                socket.send(stompFrame('SUBSCRIBE', { id: 'sub-0', destination: `/topic/chat.${chatId}` }, ''));

                // Wyślij kolejną wiadomość przez REST i zmierz czas dostarczenia ramki STOMP
                sentAt = Date.now();
                const messageRes = http.post(
                    `${BASE_URL}/api/widget/chat/${chatId}/messages`,
                    JSON.stringify({ content: 'k6 ping', messageType: 'TEXT' }),
                    { headers: jsonHeaders({ 'X-Customer-Session': customerSession, 'X-Forwarded-For': clientIp }) }
                );

                check(messageRes, { 'message sent 200': (r) => r.status === 200 });
            } else if (data.startsWith('MESSAGE') && data.includes('NEW_MESSAGE')) {
                wsDelivery.add(Date.now() - sentAt);
                socket.close();
            }
        });

        socket.on('error', () => wsConnectErrors.add(1));
        socket.setTimeout(() => socket.close(), 5000);
    });

    check(wsRes, { 'ws status 101': (r) => r && r.status === 101 });

    sleep(1);
}

