# Raport z testów modułu `lingrochat-tests`

**Projekt:** LingroChat  
**Moduł testowy:** `lingrochat-tests`  
**Data wykonania testów:** 2026-05-06  
**System operacyjny:** Windows 11  
**Cel raportu:** zebranie wyników testów jednostkowych, integracyjnych i wydajnościowych jako materiał źródłowy do pracy inżynierskiej.

---

## 1. Cel i zakres testów

Moduł `lingrochat-tests` jest wydzielonym modułem Maven, którego zadaniem jest weryfikacja jakości aplikacji LingroChat bez mieszania kodu testowego z kodem produkcyjnym. Aplikacja produkcyjna `lingrochat-app` nie zależy od modułu testowego.

Zakres testów obejmuje:

| Obszar | Typ testu | Główne sprawdzane elementy |
|---|---|---|
| Logika domenowa | jednostkowe | `ChatService`, sesje czatu, wiadomości, przypisywanie agentów, blokada czatu |
| REST API | integracyjne | autoryzacja, klucze API, widget, analityka, dashboard czatów, typing indicator |
| WebSocket/STOMP | integracyjne | dostarczanie zdarzeń `NEW_CHAT`, `AGENT_JOINED`, `NEW_MESSAGE` |
| Redis | integracyjne | obecność agentów, kolejka oczekujących czatów, cache aktywnych sesji |
| Bezpieczeństwo | integracyjne | JWT, RBAC, API key, dezaktywacja kluczy, domeny, CORS |
| Wydajność | obciążeniowe k6 | REST widgetu + WebSocket, opóźnienia i błędy przy 50 VU |
| Pokrycie kodu | JaCoCo | pokrycie linii, instrukcji i gałęzi dla modułów aplikacji |

---

## 2. Środowisko testowe

| Element | Wartość / opis |
|---|---|
| Maven | Apache Maven `3.9.6` |
| Java | Oracle JDK `25.0.2` |
| Spring Boot | `4.0.1` |
| Baza danych | PostgreSQL z `docker-compose.yml`, port `5432` |
| Redis | Redis z `docker-compose.yml`, port `6379` |
| Testcontainers | `1.21.3` |
| k6 | uruchamiane z `C:\Program Files\k6\k6.exe` |
| Profil testów integracyjnych | `test` |
| Backend dla k6 | `http://localhost:8081` |

Uwagi środowiskowe:

1. Testy jednostkowe nie wymagają Dockera, Springa ani bazy danych.
2. Testy integracyjne domyślnie używają Testcontainers.
3. W badanym środowisku Docker CLI działał, ale Testcontainers nie potrafił użyć środowiska Docker Desktop przez named pipe. W związku z tym pełne testy integracyjne uruchomiono w trybie lokalnej infrastruktury: `LINGRO_USE_LOCAL_INFRA=true`.
4. Test k6 wymagał działającego backendu na porcie `8081` oraz aktywnego klucza API. W raporcie klucz API został zanonimizowany.

---

## 3. Komendy użyte podczas testowania

### 3.1. Testy jednostkowe

```powershell
cd C:\Users\1\Desktop\LingroChatApp\LingroChat
mvn -pl lingrochat-tests -am test
```

### 3.2. Pełny pakiet testów integracyjnych — próba z Testcontainers

```powershell
cd C:\Users\1\Desktop\LingroChatApp\LingroChat
mvn -pl lingrochat-tests -am verify
```

Wynik próby:

- build Maven zakończył się statusem `SUCCESS`,
- testy jednostkowe zostały wykonane poprawnie,
- testy integracyjne zostały pominięte, ponieważ Testcontainers nie znalazł poprawnego środowiska Docker,
- komunikat diagnostyczny: `Could not find a valid Docker environment`.

### 3.3. Uruchomienie lokalnej infrastruktury

```powershell
cd C:\Users\1\Desktop\LingroChatApp\LingroChat
docker compose up -d postgres redis
docker compose ps
```

Wynik:

- `lingrochat-postgres` — `healthy`, port `5432`,
- `lingrochat-redis` — `healthy`, port `6379`.

### 3.4. Pełny pakiet testów integracyjnych z lokalną infrastrukturą

```powershell
cd C:\Users\1\Desktop\LingroChatApp\LingroChat
$env:LINGRO_USE_LOCAL_INFRA = "true"
mvn -pl lingrochat-tests -am verify
```

### 3.5. Test z pominięciem testów integracyjnych

```powershell
cd C:\Users\1\Desktop\LingroChatApp\LingroChat
mvn -pl lingrochat-tests -am verify "-DskipITs=true"
```

### 3.6. Uruchomienie pojedynczej klasy WebSocket

```powershell
cd C:\Users\1\Desktop\LingroChatApp\LingroChat
$env:LINGRO_USE_LOCAL_INFRA = "true"
mvn -pl lingrochat-tests -am verify "-Dit.test=WebSocketEventsIT"
```

### 3.7. Pełny pakiet po rozszerzeniu testów i wygenerowaniu JaCoCo

```powershell
cd C:\Users\1\Desktop\LingroChatApp\LingroChat
docker compose up -d postgres redis
$env:LINGRO_USE_LOCAL_INFRA = "true"
mvn -pl lingrochat-tests -am verify
```

Wynik po rozszerzeniu modułu `lingrochat-tests`:

- testy jednostkowe Surefire: `5`, failures `0`, errors `0`, skipped `0`,
- testy integracyjne Failsafe: `40`, failures `0`, errors `0`, skipped `0`,
- raport JaCoCo aggregate wygenerowany w `lingrochat-tests/target/site/jacoco-aggregate/index.html`.

### 3.8. Test wydajnościowy k6

```powershell
cd C:\Users\1\Desktop\LingroChatApp\LingroChat

& "C:\Program Files\k6\k6.exe" run `
  -e BASE_URL=http://localhost:8081 `
  -e ORIGIN=http://localhost:5173 `
  -e PAGE_URL=http://localhost:5173 `
  -e API_KEY=<API_KEY_REDACTED> `
  -e VUS=50 `
  -e DURATION=1m `
  .\lingrochat-tests\performance\chat-websocket-k6.js
```

Uwagi:

- `PAGE_URL` został przekazany w komendzie, ale aktualny skrypt `chat-websocket-k6.js` go nie wykorzystuje.
- Skrypt wykorzystuje zmienne: `BASE_URL`, `WS_URL` opcjonalnie, `API_KEY`, `VUS`, `DURATION`, `ORIGIN`.

---

## 4. Wyniki testów Maven

### 4.1. Podsumowanie globalne

| Pakiet | Liczba testów | Sukcesy | Błędy | Porażki asercji | Pominięte | Status |
|---|---:|---:|---:|---:|---:|---|
| Testy jednostkowe Surefire | 5 | 5 | 0 | 0 | 0 | OK |
| Testy integracyjne Failsafe | 40 | 40 | 0 | 0 | 0 | OK |
| Test WebSocket jako pojedyncza klasa | 2 | 2 | 0 | 0 | 0 | OK |
| k6, test wydajnościowy | 2950 iteracji | 11800 checks | 0 | 0 | 0 | OK |
| JaCoCo aggregate | 6 modułów aplikacji | — | — | — | — | OK |

### 4.2. Testy jednostkowe

Źródło wyniku: `lingrochat-tests/target/surefire-reports/pl.lingrochat.tests.unit.ChatServiceUnitTest.txt`

| Klasa testowa | Testy | Failures | Errors | Skipped | Czas |
|---|---:|---:|---:|---:|---:|
| `ChatServiceUnitTest` | 5 | 0 | 0 | 0 | `1.113 s` |

Testowane przypadki:

| Nazwa testu | Sprawdzany scenariusz | Testowane elementy |
|---|---|---|
| `startChatSession_createsPendingSessionAndPublishesNewChat` | utworzenie sesji `PENDING`, zapis pierwszej wiadomości i publikacja `NEW_CHAT` | `ChatService`, `ChatSessionRepository`, `MessageRepository`, `ChatQueueStore`, `ChatSessionCache`, `WebSocketMessageSender` |
| `startChatSession_withoutContent_doesNotSaveMessage` | start czatu bez treści nie zapisuje pustej wiadomości | walidacja logiki zapisu wiadomości |
| `startChatSession_rejectsWhenCustomerHasActiveSession` | klient nie może mieć drugiego aktywnego czatu | kontrola reguły domenowej aktywnej sesji |
| `sendAgentMessage_assignsAgentAndEmitsAgentJoined` | pierwsza wiadomość agenta przypisuje agenta, aktywuje czat i emituje zdarzenia | `AGENT_JOINED`, `NEW_MESSAGE`, `firstResponseAt` |
| `sendAgentMessage_rejectsWhenChatIsLockedByAnotherAgent` | inny agent nie może pisać w cudzym czacie | `ChatLockedException`, blokada przypisania agenta |

---

## 5. Wyniki testów integracyjnych

Źródła wyników:

- `lingrochat-tests/target/failsafe-reports/*.txt`,
- `lingrochat-tests/target/failsafe-reports/TEST-*.xml`.

Po rozszerzeniu modułu testowego pełny pakiet Failsafe obejmuje `40` testów integracyjnych. Źródłem poniższych danych są raporty z ostatniego pełnego uruchomienia:

- `lingrochat-tests/target/failsafe-reports/failsafe-summary.xml`,
- `lingrochat-tests/target/failsafe-reports/*.txt`,
- `lingrochat-tests/target/failsafe-reports/TEST-*.xml`.

| Klasa testowa | Obszar | Testy | Failures | Errors | Skipped | Czas |
|---|---|---:|---:|---:|---:|---:|
| `RedisIntegrationIT` | Redis + PostgreSQL | 3 | 0 | 0 | 0 | `7.310 s` |
| `AnalyticsRestIT` | REST API, analityka | 2 | 0 | 0 | 0 | `0.406 s` |
| `ApiKeyRestIT` | REST API, klucze API | 5 | 0 | 0 | 0 | `0.503 s` |
| `AuthRestIT` | REST API, rejestracja i logowanie | 4 | 0 | 0 | 0 | `0.495 s` |
| `ChatRestIT` | REST API, dashboard czatów | 7 | 0 | 0 | 0 | `0.779 s` |
| `TypingRestIT` | REST API, typing indicator | 2 | 0 | 0 | 0 | `0.206 s` |
| `WidgetChatRestIT` | REST API, widget | 9 | 0 | 0 | 0 | `0.728 s` |
| `SecurityIT` | bezpieczeństwo | 6 | 0 | 0 | 0 | `0.234 s` |
| `WebSocketEventsIT` | WebSocket/STOMP | 2 | 0 | 0 | 0 | `0.672 s` |
| **Razem** | — | **40** | **0** | **0** | **0** | — |

### 5.1. REST API — autoryzacja

Plik: `rest/AuthRestIT.java`

| Endpoint / scenariusz | Oczekiwany wynik | Weryfikacja |
|---|---|---|
| `POST /api/auth/register` | `200 OK`, token, dane użytkownika | zapis użytkownika w `UserRepository`, zapis organizacji w `OrganizationRepository` |
| duplikat e-mail przy rejestracji | błąd klienta `4xx` | walidacja konfliktu danych |
| `POST /api/auth/login` z poprawnymi danymi | `200 OK`, token JWT | poprawność logowania |
| `POST /api/auth/login` z błędnym hasłem | `401` albo `403` | odmowa dostępu |

Testowane komponenty: `AuthController`, `AuthService`, `UserRepository`, `OrganizationRepository`, `JwtTokenProvider`, PostgreSQL.

### 5.2. REST API — klucze API

Plik: `rest/ApiKeyRestIT.java`

| Endpoint / scenariusz | Oczekiwany wynik | Weryfikacja |
|---|---|---|
| `POST /api/api-keys` jako `ADMIN` | `200 OK`, zwrócony pełny klucz | nowy klucz widoczny w `ApiKeyRepository` |
| `GET /api/api-keys` jako `ADMIN` | `200 OK`, lista kluczy | odpowiedź niepusta |
| `DELETE /api/api-keys/{id}` jako `ADMIN` | `200 OK` | klucz oznaczony jako nieaktywny w `ApiKeyRepository` |
| `DELETE /api/api-keys/{id}` z innej organizacji | `4xx` | ochrona przed zarządzaniem cudzym kluczem |
| `POST /api/widget/init` ze zdezaktywowanym kluczem | `401 Unauthorized` | zdezaktywowany API key nie inicjuje widgetu |

Testowane komponenty: `ApiKeyController`, `ApiKeyService`, `ApiKeyRepository`, JWT/RBAC, PostgreSQL.

### 5.3. REST API — widget

Plik: `rest/WidgetChatRestIT.java`

| Endpoint / scenariusz | Oczekiwany wynik | Weryfikacja |
|---|---|---|
| `POST /api/widget/chat/start` | `200 OK`, sesja `PENDING` | zapis `ChatSession` i pierwszej wiadomości w PostgreSQL |
| `POST /api/widget/init` | `200 OK`, `customerSessionId`, `config` | inicjalizacja klienta widgetu |
| `POST /api/widget/init` z istniejącą sesją klienta | `200 OK` | zwracany ten sam `customerSessionId` |
| `POST /api/widget/init` z dozwolonym `Referer` dla klucza domenowego | `200 OK` | walidacja domeny API key dopuszcza prawidłowy adres strony |
| `POST /api/widget/chat/{id}/messages` | `200 OK` | zapis kolejnej wiadomości klienta, `senderType=CUSTOMER` |
| `GET /api/widget/chat/{id}/messages` | `200 OK` | historia zawiera wiadomość klienta i agenta |
| `POST /api/widget/chat/{id}/rate` po zamknięciu czatu | `200 OK` | zapis oceny i komentarza w `ChatSession` |
| `POST /api/widget/chat/{id}/rate` przed zamknięciem czatu | `400 Bad Request` | brak możliwości oceny aktywnej rozmowy |
| `POST /api/widget/chat/{id}/messages` z pustą treścią | `400 Bad Request` | walidacja treści wiadomości |

Testowane komponenty: `WidgetController`, `WidgetService`, `ChatService`, `ChatSessionRepository`, `MessageRepository`, `ApiKeyService`, PostgreSQL.

### 5.4. REST API — dashboard czatów agenta

Plik: `rest/ChatRestIT.java`

| Endpoint / scenariusz | Oczekiwany wynik | Weryfikacja |
|---|---|---|
| `GET /api/chats` | `200 OK`, lista czatów organizacji | lista zawiera nowo utworzony czat |
| `POST /api/chats/{id}/assign` | `200 OK`, status `ACTIVE` | czat przypisany do bieżącego agenta w PostgreSQL |
| `POST /api/chats/{id}/messages` | `200 OK`, `senderType=AGENT` | zapis wiadomości agenta |
| `GET /api/chats/{id}/messages` | `200 OK` | historia zawiera wiadomość klienta i agenta |
| `GET /api/chats/{id}/access` | `200 OK` | właściciel może pisać, inny agent ma tylko odczyt |
| `POST /api/chats/{id}/messages` jako inny agent | `403 Forbidden` | egzekwowanie blokady przypisanego czatu |
| `POST /api/chats/{id}/messages` z pustą treścią | `400 Bad Request` | walidacja payloadu |
| `POST /api/chats/{id}/close` | `200 OK`, status `CLOSED` | czat zamknięty, dodana wiadomość systemowa |

Testowane komponenty: `ChatController`, `ChatService`, `ChatSessionRepository`, `MessageRepository`, `RedisLockService`, `ChatSessionCache`, `WebSocketMessageSender`, JWT/RBAC, PostgreSQL, Redis.

### 5.5. REST API — analityka

Plik: `rest/AnalyticsRestIT.java`

| Endpoint / scenariusz | Oczekiwany wynik | Weryfikacja |
|---|---|---|
| `GET /api/analytics?days=7` | `200 OK` | pola: `totalConversations`, `totalMessages`, `averageResponseTime`, `dailyStats`, `hourlyStats` |
| `GET /api/analytics/queue` | `200 OK` | pola: `waitingCount`, `onlineAgentsCount` |

Testowane komponenty: `AnalyticsController`, `AnalyticsService`, repozytoria JPA, `ChatQueueStore`, `PresenceStore`.

### 5.6. Redis

Plik: `redis/RedisIntegrationIT.java`

| Scenariusz | Oczekiwany wynik | Weryfikacja |
|---|---|---|
| agent online/offline | licznik online rośnie i wraca do wartości początkowej | `PresenceStore` |
| start czatu | sesja trafia do Redis cache i kolejki, a jednocześnie istnieje w PostgreSQL | `ChatSessionCache`, `ChatQueueStore`, `ChatSessionRepository` |
| przypisanie agenta | czat znika z kolejki oczekujących | `ChatQueueStore`, `ChatService.assignAgent` |

Testowane komponenty: `RedisPresenceService`, `RedisChatQueueService`, `RedisChatSessionService`, `ChatService`, Redis, PostgreSQL.

### 5.7. WebSocket/STOMP

Plik: `websocket/WebSocketEventsIT.java`

| Scenariusz | Oczekiwany wynik | Weryfikacja |
|---|---|---|
| subskrypcja `/topic/organization.{id}.chats` | po starcie sesji dociera zdarzenie `NEW_CHAT` | payload zawiera `action=NEW_CHAT`, `chatSessionId` |
| subskrypcja `/topic/chat.{id}` | po wiadomości agenta docierają `AGENT_JOINED` i `NEW_MESSAGE` | dwie ramki w limicie czasu |

Testowane komponenty: `WebSocketConfig`, `WebSocketAuthInterceptor`, `WebSocketService`, broker STOMP, `ChatService`.

### 5.8. Bezpieczeństwo

Plik: `security/SecurityIT.java`

| Scenariusz | Oczekiwany wynik | Weryfikacja |
|---|---|---|
| dostęp do chronionego endpointu bez JWT | `401` albo `403` | ochrona endpointów |
| błędny JWT | `401` albo `403` | odrzucenie tokenu |
| użytkownik `AGENT` na endpoint `ADMIN` | `403` | RBAC |
| błędny API key dla widgetu | `401` albo `403` | walidacja klucza API |
| niedozwolony `Origin` dla klucza domenowego | `401` albo `403` | walidacja domeny |
| CORS preflight z dozwolonego origin | sukces `2xx` | konfiguracja CORS |

Testowane komponenty: `SecurityConfig`, `JwtAuthenticationFilter`, `JwtTokenProvider`, `CustomUserDetailsService`, `ApiKeyService`, CORS.

### 5.9. REST API — typing indicator

Plik: `rest/TypingRestIT.java`

| Endpoint / scenariusz | Oczekiwany wynik | Weryfikacja |
|---|---|---|
| `POST /api/typing/customer` + `GET /api/typing/{id}/preview` | `200 OK` | zapis i odczyt podglądu wpisywania klienta |
| `POST /api/typing/agent` + `GET /api/typing/{id}/preview` | `200 OK` | zapis i odczyt podglądu wpisywania agenta |

Testowane komponenty: `TypingController`, Redis-backed typing store/service, JWT, `ChatService`, PostgreSQL.

---

## 6. Raport pokrycia kodu JaCoCo

Po dodaniu `jacoco-maven-plugin` w `lingrochat-tests/pom.xml` pełne uruchomienie `mvn -pl lingrochat-tests -am verify` generuje raport agregowany dla modułów aplikacji.

Artefakty JaCoCo:

| Artefakt | Lokalizacja |
|---|---|
| Plik wykonawczy JaCoCo | `lingrochat-tests/target/jacoco.exec` |
| Raport HTML aggregate | `lingrochat-tests/target/site/jacoco-aggregate/index.html` |
| Raport XML aggregate | `lingrochat-tests/target/site/jacoco-aggregate/jacoco.xml` |
| Raport CSV aggregate | `lingrochat-tests/target/site/jacoco-aggregate/jacoco.csv` |

### 6.1. Globalne pokrycie JaCoCo

| Metryka | Pokryte | Niepokryte | Pokrycie |
|---|---:|---:|---:|
| Instrukcje | `5090` | `3535` | `59.01%` |
| Gałęzie | `155` | `340` | `31.31%` |
| Linie | `1273` | `796` | `61.53%` |

### 6.2. Pokrycie JaCoCo według modułów

| Moduł | Instrukcje | Gałęzie | Linie | Linie pokryte / niepokryte |
|---|---:|---:|---:|---:|
| `lingrochat-app` | `37.50%` | `0.00%` | `33.33%` | `1 / 2` |
| `lingrochat-api` | `51.28%` | `29.17%` | `53.15%` | `456 / 402` |
| `lingrochat-core` | `71.31%` | `39.88%` | `78.69%` | `458 / 124` |
| `lingrochat-security` | `93.95%` | `87.50%` | `97.78%` | `88 / 2` |
| `lingrochat-infra-jpa` | `100.00%` | `0.00%` | `100.00%` | `12 / 0` |
| `lingrochat-infra-redis` | `47.27%` | `20.55%` | `49.24%` | `258 / 266` |

Interpretacja:

1. Najlepiej pokryte są moduły `lingrochat-security`, `lingrochat-infra-jpa` i logika domenowa w `lingrochat-core`.
2. `lingrochat-api` ma umiarkowane pokrycie, które wzrosło po dodaniu `ChatRestIT`, `TypingRestIT` oraz rozszerzeniu testów widgetu i kluczy API.
3. Najniższe pokrycie dotyczy `lingrochat-infra-redis` oraz cienkiego modułu startowego `lingrochat-app`; w przypadku modułu startowego niskie pokrycie jest typowe, bo zawiera głównie klasę uruchomieniową.
4. Pokrycie gałęzi jest niższe niż pokrycie linii, co wskazuje na dalszą potrzebę dodawania scenariuszy negatywnych i wariantów warunkowych.

---

## 7. Wyniki testu wydajnościowego k6

Plik scenariusza: `performance/chat-websocket-k6.js`

### 7.1. Konfiguracja testu

| Parametr | Wartość |
|---|---|
| Narzędzie | k6 |
| Backend | `http://localhost:8081` |
| Origin | `http://localhost:5173` |
| Liczba wirtualnych użytkowników | `50` |
| Czas trwania | `1m` |
| Scenariusz | `constant-vus` |
| API key | aktywny klucz, zanonimizowany w raporcie |

### 7.2. Scenariusz testu k6

Każda iteracja wykonywała następujące kroki:

1. `POST /api/widget/init` — inicjalizacja klienta widgetu.
2. `POST /api/widget/chat/start` — rozpoczęcie sesji czatu.
3. Połączenie WebSocket do `/ws`.
4. Subskrypcja `/topic/chat.{chatId}`.
5. `POST /api/widget/chat/{chatId}/messages` — wysłanie wiadomości.
6. Pomiar czasu dostarczenia ramki STOMP `NEW_MESSAGE`.

### 7.3. Progi akceptacji i wyniki

| Metryka | Próg akceptacji | Wynik | Status |
|---|---:|---:|---|
| `http_req_duration p95` | `< 500 ms` | `25.64 ms` | OK |
| `http_req_failed` | `< 1%` | `0.00%` | OK |
| `ws_connect_errors` | `< 1%` | `0.00%` | OK |
| `ws_message_delivery_ms p95` | `< 1500 ms` | `19 ms` | OK |

### 7.4. Szczegółowe metryki k6

| Metryka | Wartość |
|---|---:|
| `checks_total` | `11800` |
| `checks_succeeded` | `11800 / 11800`, `100.00%` |
| `checks_failed` | `0 / 11800`, `0.00%` |
| `iterations` | `2950` |
| `http_reqs` | `8850` |
| `http_req_duration avg` | `10.07 ms` |
| `http_req_duration med` | `7.07 ms` |
| `http_req_duration max` | `100.2 ms` |
| `http_req_duration p90` | `18.6 ms` |
| `http_req_duration p95` | `25.64 ms` |
| `ws_sessions` | `2950` |
| `ws_msgs_sent` | `5900` |
| `ws_msgs_received` | `5900` |
| `ws_session_duration avg` | `7.85 ms` |
| `ws_session_duration p95` | `20.86 ms` |
| `ws_message_delivery_ms avg` | `6.35 ms` |
| `ws_message_delivery_ms med` | `4 ms` |
| `ws_message_delivery_ms max` | `46 ms` |
| `ws_message_delivery_ms p90` | `11.09 ms` |
| `ws_message_delivery_ms p95` | `19 ms` |
| Transfer odebrany | `9.0 MB` |
| Transfer wysłany | `4.0 MB` |

### 7.5. Wynik końcowy k6

Wynik testu k6: **pozytywny**.  
Wszystkie progi zdefiniowane w `options.thresholds` zostały spełnione, a odsetek błędów HTTP i WebSocket wyniósł `0.00%`.

---

## 8. Macierz pokrycia funkcjonalnego

| Funkcja aplikacji | Test / plik | Poziom | Status pokrycia |
|---|---|---|---|
| Rejestracja organizacji i użytkownika | `AuthRestIT` | integracyjny REST | pokryte |
| Logowanie i generowanie JWT | `AuthRestIT` | integracyjny REST | pokryte |
| Odrzucenie złego hasła | `AuthRestIT` | integracyjny REST/security | pokryte |
| Tworzenie klucza API | `ApiKeyRestIT` | integracyjny REST | pokryte |
| Lista kluczy API | `ApiKeyRestIT` | integracyjny REST | pokryte |
| Dezaktywacja klucza API | `ApiKeyRestIT` | integracyjny REST/security | pokryte |
| Odrzucenie zdezaktywowanego klucza API | `ApiKeyRestIT` | integracyjny REST/security | pokryte |
| Inicjalizacja widgetu | `WidgetChatRestIT`, k6 | integracyjny + wydajnościowy | pokryte |
| Ponowne użycie istniejącej sesji widgetu | `WidgetChatRestIT` | integracyjny REST | pokryte |
| Walidacja dozwolonego `Referer` dla klucza domenowego | `WidgetChatRestIT` | integracyjny REST/security | pokryte |
| Start czatu z widgetu | `WidgetChatRestIT`, `ChatServiceUnitTest`, k6 | unit + integracyjny + wydajnościowy | pokryte |
| Zapis pierwszej wiadomości klienta | `ChatServiceUnitTest`, `WidgetChatRestIT` | unit + integracyjny | pokryte |
| Wysyłka kolejnej wiadomości klienta | `WidgetChatRestIT`, k6 | integracyjny + wydajnościowy | pokryte |
| Historia wiadomości widgetu | `WidgetChatRestIT` | integracyjny REST | pokryte |
| Ocena zamkniętego czatu | `WidgetChatRestIT` | integracyjny REST | pokryte |
| Odrzucenie oceny aktywnego czatu | `WidgetChatRestIT` | integracyjny REST | pokryte |
| Brak zapisu pustej wiadomości | `ChatServiceUnitTest` | unit | pokryte |
| Blokada wielu aktywnych sesji klienta | `ChatServiceUnitTest` | unit | pokryte |
| Przypisanie agenta do czatu | `ChatServiceUnitTest`, `RedisIntegrationIT`, `WebSocketEventsIT` | unit + integracyjny | pokryte |
| Lista czatów dashboardu | `ChatRestIT` | integracyjny REST | pokryte |
| Przypisanie agenta przez REST | `ChatRestIT` | integracyjny REST | pokryte |
| Wysyłka wiadomości agenta przez REST | `ChatRestIT` | integracyjny REST | pokryte |
| Historia wiadomości dashboardu | `ChatRestIT` | integracyjny REST | pokryte |
| Informacja o dostępie do czatu | `ChatRestIT` | integracyjny REST | pokryte |
| Zamknięcie czatu przez REST | `ChatRestIT` | integracyjny REST | pokryte |
| Blokada czatu przypisanego do innego agenta | `ChatServiceUnitTest` | unit | pokryte |
| Kolejka oczekujących czatów | `RedisIntegrationIT`, `AnalyticsRestIT` | integracyjny Redis/REST | pokryte |
| Cache aktywnych sesji | `RedisIntegrationIT` | integracyjny Redis | pokryte |
| Obecność agentów online/offline | `RedisIntegrationIT`, `AnalyticsRestIT` | integracyjny Redis/REST | pokryte |
| Analityka rozmów | `AnalyticsRestIT` | integracyjny REST | pokryte częściowo |
| WebSocket: nowy czat | `WebSocketEventsIT` | integracyjny WebSocket | pokryte |
| WebSocket: agent dołączył | `WebSocketEventsIT` | integracyjny WebSocket | pokryte |
| WebSocket: nowa wiadomość | `WebSocketEventsIT`, k6 | integracyjny + wydajnościowy | pokryte |
| JWT dla endpointów chronionych | `SecurityIT` | integracyjny security | pokryte |
| RBAC `ADMIN`/`AGENT` | `SecurityIT` | integracyjny security | pokryte |
| Walidacja API key | `SecurityIT`, `WidgetChatRestIT`, k6 | integracyjny + wydajnościowy | pokryte |
| Walidacja domeny `Origin` | `SecurityIT` | integracyjny security | pokryte |
| CORS preflight | `SecurityIT` | integracyjny security | pokryte |
| Typing indicator klienta | `TypingRestIT` | integracyjny REST/Redis | pokryte |
| Typing indicator agenta | `TypingRestIT` | integracyjny REST/Redis | pokryte |
| Wydajność REST widgetu | k6 | obciążeniowy | pokryte |
| Wydajność dostarczania WebSocket | k6 | obciążeniowy | pokryte |
| Pokrycie kodu linii/instrukcji/gałęzi | JaCoCo | raport coverage | pokryte raportem |

---

## 9. Elementy aplikacji słabiej pokryte lub niepokryte

Na podstawie inwentaryzacji kontrolerów REST i istniejących testów widoczne są następujące luki:

| Obszar | Status | Uwagi |
|---|---|---|
| `ChatController` | pokryte najważniejsze ścieżki | dodano `ChatRestIT`: lista, assign, message, history, access, close oraz scenariusze negatywne |
| `WidgetController` | pokryte najważniejsze ścieżki | dodano historię, wysyłkę kolejnej wiadomości, ocenę czatu, reuse sesji i walidację domeny przez `Referer` |
| `ApiKeyController` | pokryte podstawowe i krytyczne ścieżki | dodano dezaktywację, blokadę cross-org i odrzucenie zdezaktywowanego klucza przez widget |
| `TeamController` | brak | brak testów REST dla zarządzania zespołem |
| `SettingsController` | brak | brak testów REST ustawień organizacji/widgetu |
| `PresenceController` | brak REST IT | obecność testowana przez port Redis, brak testów endpointów `/api/presence/*` |
| `NoteController` | brak | brak testów notatek |
| `AnnouncementController` | brak | brak testów ogłoszeń |
| `TypingController` | częściowo | dodano testy REST/Redis; nadal brak osobnego testu WebSocket dla typing indicator |
| Frontend landing/dashboard/widget | poza zakresem | brak testów UI/E2E |
| Pokrycie kodu JaCoCo | dodane | raport aggregate generowany w `target/site/jacoco-aggregate`; dalszy cel to zwiększanie branch coverage |

---

## 10. Problemy i obserwacje z uruchomień

### 10.1. Testcontainers

Pierwsze uruchomienie pełnego pakietu integracyjnego z domyślną konfiguracją Testcontainers zakończyło się sukcesem procesu Maven, ale testy integracyjne zostały pominięte.

Przyczyna:

```text
Could not find a valid Docker environment
```

Mimo że `docker version` pokazywał działający Docker Desktop, biblioteka Testcontainers nie potrafiła poprawnie połączyć się z daemonem. Zastosowane obejście:

```powershell
$env:LINGRO_USE_LOCAL_INFRA = "true"
mvn -pl lingrochat-tests -am verify
```

W tym trybie testy korzystają z lokalnych usług:

- PostgreSQL: `localhost:5432`,
- Redis: `localhost:6379`.

### 10.2. PowerShell i parametry Maven `-D`

Dla PowerShell zalecane jest cytowanie parametrów Maven zawierających kropki lub znaki specjalne:

```powershell
mvn -pl lingrochat-tests -am verify "-DskipITs=true"
mvn -pl lingrochat-tests -am verify "-Dit.test=WebSocketEventsIT"
```

### 10.3. k6 i backend

Pierwsza próba testu k6 bez działającego backendu kończyła się błędami połączenia:

```text
dial tcp 127.0.0.1:8081: connectex: No connection could be made because the target machine actively refused it.
```

Po uruchomieniu backendu i przekazaniu aktywnego klucza API test k6 zakończył się sukcesem.

### 10.4. Uwagi po rozszerzeniu testów

Po dodaniu nowych testów integracyjnych wykryto i ustabilizowano kilka kwestii kontraktowych:

1. Test domenowego klucza API dla widgetu oparto o nagłówek `Referer`, ponieważ jest to naturalny nośnik pełnego adresu strony osadzającej widget i pozwala sprawdzić walidację domeny bez konfliktu z globalną konfiguracją CORS.
2. Test `ChatRestIT` potwierdza aktualny kontrakt JSON pola `readOnly` dla informacji o dostępie do czatu.
3. Pełne uruchomienie po rozszerzeniu zakończyło się wynikiem `40/40` testów integracyjnych bez błędów i porażek asercji.

---

## 11. Artefakty wynikowe

| Artefakt | Lokalizacja |
|---|---|
| Raport Surefire dla testów jednostkowych | `lingrochat-tests/target/surefire-reports/` |
| Raporty Failsafe dla testów integracyjnych | `lingrochat-tests/target/failsafe-reports/` |
| Skrypt k6 | `lingrochat-tests/performance/chat-websocket-k6.js` |
| Dokumentacja k6 | `lingrochat-tests/performance/README.md` |
| Raport JaCoCo HTML aggregate | `lingrochat-tests/target/site/jacoco-aggregate/index.html` |
| Raport JaCoCo XML aggregate | `lingrochat-tests/target/site/jacoco-aggregate/jacoco.xml` |
| Raport JaCoCo CSV aggregate | `lingrochat-tests/target/site/jacoco-aggregate/jacoco.csv` |
| Niniejszy raport | `lingrochat-tests/RAPORT_TESTOW.md` |

---

## 12. Wnioski

1. Moduł `lingrochat-tests` skutecznie oddziela testy od kodu produkcyjnego i pozwala uruchamiać testy jednostkowe, integracyjne oraz wydajnościowe niezależnie od aplikacji produkcyjnej.
2. Testy jednostkowe `ChatServiceUnitTest` potwierdzają poprawność kluczowych reguł domenowych obsługi czatu.
3. Testy integracyjne REST/WebSocket/Redis/Security potwierdzają poprawną współpracę warstw: API, domeny, JPA, Redis, security i WebSocket.
4. Test k6 przy obciążeniu `50` wirtualnych użytkowników przez `1` minutę spełnił wszystkie przyjęte progi akceptacji.
5. Po rozszerzeniu testów pokryto najważniejsze ścieżki `ChatController`, `WidgetController`, `ApiKeyController` oraz `TypingController`.
6. Raport JaCoCo zapewnia procentowy pomiar pokrycia kodu: globalnie `61.53%` linii, `59.01%` instrukcji i `31.31%` gałęzi.
7. Największą dalszą luką pozostają kontrolery administracyjne i funkcje poboczne: zespół, ustawienia, obecność REST, notatki, ogłoszenia oraz testy UI/E2E frontendów.
8. Do pracy inżynierskiej można wykorzystać raport jako opis metodyki testowania, środowiska, wyników, pokrycia kodu oraz ograniczeń eksperymentu.

---

## 13. Rekomendacje dalszych prac

1. Rozszerzyć testy REST o kontrolery: `TeamController`, `SettingsController`, `PresenceController`, `NoteController`, `AnnouncementController`.
2. Dodać scenariusze WebSocket dla typing indicator.
3. Dodać więcej testów negatywnych dla rate limitów, walidacji payloadów, wygasłych kluczy API i przypadków brzegowych CORS/domen.
4. Zwiększać pokrycie gałęzi JaCoCo, szczególnie w `lingrochat-api` i `lingrochat-infra-redis`.
5. Dodać testy E2E frontendów `dashboard` i `widget`, np. Playwright/Cypress.
6. Zintegrować k6 z pipeline CI jako etap opcjonalny lub nightly.
7. Zapisywać wyniki k6 do pliku `--summary-export`, aby uzyskać automatycznie wersjonowalny artefakt JSON.

