# lingrochat-tests

Wydzielony moduł testów LingroChat - **całkowicie odseparowany** od kodu produkcyjnego.
Aplikacja produkcyjna (`lingrochat-app`) nie zależy od tego modułu.

## Pokrycie wymagań z tabeli akceptacji

| Obszar         | Plik                                                                 | Rodzaj          |
|----------------|----------------------------------------------------------------------|-----------------|
| REST API       | `rest/AuthRestIT.java`, `rest/ApiKeyRestIT.java`, `rest/WidgetChatRestIT.java`, `rest/AnalyticsRestIT.java` | integracyjny    |
| Logika domenowa| `unit/ChatServiceUnitTest.java`                                      | jednostkowy     |
| WebSocket      | `websocket/WebSocketEventsIT.java`                                   | integracyjny    |
| Redis          | `redis/RedisIntegrationIT.java`                                      | integracyjny    |
| Bezpieczeństwo | `security/SecurityIT.java`                                           | integracyjny    |
| Wydajność      | `performance/chat-websocket-k6.js`                                   | obciążeniowy    |

## Konwencje nazewnictwa

- `*UnitTest.java` - testy jednostkowe (Surefire, czyste mocki, **bez Dockera, bez Springa**).
- `*IT.java`       - testy integracyjne (Failsafe, **wymagają Dockera** - Testcontainers Postgres + Redis).

## Architektura

- `support/AbstractIntegrationTest` - bazowa klasa IT: pełen kontekst Spring Boot na losowym porcie,
  PostgreSQL + Redis na Testcontainers (singleton per JVM), profil `test`.
- `support/TestcontainersConfig` - jednorazowe uruchomienie kontenerów + dynamiczne właściwości Spring.
- `support/DockerEnabledCondition` - automatycznie pomija testy IT, gdy Docker niedostępny.
- `support/TestFixtures` - fabryka kompletnych danych (organizacja → admin → klucz API → klient + JWT).
- `support/TestSupportConfig` - rejestracja `TestFixtures` jako bean (importowana w `AbstractIntegrationTest`).

## Uruchamianie

```powershell
# Tylko jednostkowe (szybko, bez Dockera)
mvn -pl lingrochat-tests test

# Pełny pakiet IT (wymaga Dockera)
mvn -pl lingrochat-tests verify

# Pełny pakiet IT na lokalnym docker-compose projektu (Postgres localhost:5432, Redis localhost:6379)
# Użyj tego trybu, jeśli Docker Desktop działa, ale Testcontainers nie potrafi połączyć się z daemonem.
$env:LINGRO_USE_LOCAL_INFRA = "true"
mvn -pl lingrochat-tests -am verify

# Pominięcie IT
mvn -pl lingrochat-tests verify -DskipITs

# Konkretna klasa
mvn -pl lingrochat-tests verify -Dit.test=WebSocketEventsIT
```

## Wydajność (k6)

`performance/chat-websocket-k6.js` - test obciążeniowy WebSocket. Patrz nagłówek pliku
i `performance/README.md`.

```powershell
# Uruchomienie po podniesieniu aplikacji + Docker Compose
k6 run -e BASE_URL=http://localhost:8081 -e API_KEY=lc_xxx `
       -e VUS=50 -e DURATION=1m lingrochat-tests/performance/chat-websocket-k6.js
```

## Zależności (test scope)

Wszystkie zależności mają `<scope>test</scope>` aby nie były dziedziczone do produkcji:
- `spring-boot-starter-test` (JUnit 5, AssertJ, Mockito, MockMvc)
- `spring-security-test`
- `testcontainers` (junit-jupiter, postgresql) + `testcontainers-redis`
- `awaitility` (czekanie asynchroniczne dla WS i Redis)
- `lettuce-core` (klient Redis dla niskopoziomowych testów - opcjonalnie)

