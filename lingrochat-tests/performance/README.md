# Performance tests (k6)

Skrypty obciążeniowe dla LingroChat.

## Wymagania

- [k6](https://k6.io/docs/getting-started/installation/) (zalecane >= 0.50)
- Uruchomiona aplikacja LingroChat (`docker-compose up` z katalogu głównego repo lub `mvn spring-boot:run -pl lingrochat-app`)
- Aktywny klucz API (`X-API-Key`). Można wygenerować przez:
  - panel `/dashboard` → Ustawienia → Klucze API
  - lub testy IT (`ApiKeyRestIT#createApiKey_persistsAndReturnsValue`)

## Uruchomienie

```powershell
$env:API_KEY = "lc_<wartość_z_panelu>"
& "C:\Program Files\k6\k6.exe" run `
  -e BASE_URL=http://localhost:8081 `
  -e API_KEY=$env:API_KEY `
  -e VUS=50 `
  -e DURATION=1m `
  .\lingrochat-tests\performance\chat-websocket-k6.js
```

Jeśli `k6` jest dodane do `PATH`, można użyć krócej `k6 run ...`.

## Rate limit `/api/widget/init`

Endpoint `/api/widget/init` ma produkcyjny limit bezpieczeństwa `20/min/IP`.
Przy lokalnym teście cały ruch k6 wychodziłby z `localhost`, więc test mierzyłby
głównie blokadę antyspamową (`429 Too Many Requests`), a nie wydajność REST/WS.

Dlatego `chat-websocket-k6.js` symuluje wielu klientów nagłówkiem `X-Forwarded-For`
generowanym per VU/iteracja. To jest celowe wyłącznie dla testów obciążeniowych.
W produkcji taki nagłówek powinien być akceptowany tylko od zaufanego reverse proxy
lub load balancera.

Opcjonalnie można jawnie ustawić origin używany w teście:

```powershell
-e ORIGIN=http://localhost:5173
```

## Progi (kryterium akceptacji "Wydajność" z tabeli)

| Metryka                       | Próg     | Opis                                       |
|-------------------------------|----------|--------------------------------------------|
| `http_req_duration` p95       | < 500 ms | REST: init / start / wysyłka wiadomości    |
| `ws_message_delivery_ms` p95  | < 1500 ms| Czas od POST wiadomości do dotarcia ramki STOMP NEW_MESSAGE |
| `http_req_failed` rate        | < 1%     | Odsetek nieudanych żądań HTTP              |
| `ws_connect_errors` rate      | < 1%     | Odsetek błędów połączeń WebSocket          |

Próg jest wymuszany w `options.thresholds` w pliku skryptu - k6 zwróci kod wyjścia ≠ 0
gdy któryś z progów zostanie naruszony (idealne do CI).

