# Uruchamianie LingroChat

## Wymagania
- Java 25
- Maven 3.9+
- Docker (dla PostgreSQL i Redis)

## Krok 1: Uruchom zależności (PostgreSQL + Redis)

```powershell
# W katalogu projektu LingroChat
docker-compose up -d postgres redis
```

Sprawdź czy kontenery działają:
```powershell
docker-compose ps
```

## Krok 2: Zbuduj projekt

```powershell
mvn clean install -DskipTests
```

## Krok 3: Uruchom aplikację

### Opcja A: Przez Maven
```powershell
cd lingrochat-app
mvn spring-boot:run
```

### Opcja B: Przez JAR
```powershell
java -jar lingrochat-app/target/lingrochat-app-1.0.0-SNAPSHOT.jar
```

### Opcja C: Przez IDE (IntelliJ IDEA)
1. Otwórz klasę `LingroChatApplication.java` w module `lingrochat-app`
2. Kliknij prawym przyciskiem → "Run 'LingroChatApplication'"

## Krok 4: Sprawdź czy działa

Aplikacja uruchomi się na porcie **8081**:
- API: http://localhost:8081/api
- WebSocket: ws://localhost:8081/ws

## Zatrzymywanie

```powershell
# Zatrzymaj aplikację (Ctrl+C)

# Zatrzymaj Docker kontenery
docker-compose down

# Zatrzymaj i usuń dane
docker-compose down -v
```

## Troubleshooting

### Port 5432 jest zajęty
Zatrzymaj lokalną instalację PostgreSQL lub zmień port w `docker-compose.yml` i `application.yml`

### Port 6379 jest zajęty
Zatrzymaj lokalną instalację Redis lub zmień port

### Błąd połączenia z bazą danych
Sprawdź czy kontener postgres działa:
```powershell
docker logs lingrochat-postgres
```
