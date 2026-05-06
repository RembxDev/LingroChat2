# LingroChat - Moduł komunikacji na żywo z wykorzystaniem WebSockets

Aplikacja do komunikacji na żywo (Live Chat) dla platform E-commerce.

## 📋 Wymagania

- **Docker Desktop** - dla PostgreSQL i Redis
- **Java 25** (Oracle OpenJDK 25.0.1)
- **Maven 3.8+**
- **Node.js 18+**

## 🚀 Szybki start

### Krok 1: Uruchom infrastrukturę (PostgreSQL + Redis)

```powershell
cd C:\Users\1\Desktop\LingroChatApp\LingroChat

# Uruchom skrypt (zalecane)
.\start-dev.ps1

# LUB ręcznie:
docker-compose up -d
```

### Krok 2: Uruchom Backend (w osobnym terminalu)

```powershell
cd C:\Users\1\Desktop\LingroChatApp\LingroChat
mvn spring-boot:run
```

### Krok 3: Uruchom Frontend (w osobnych terminalach)

```powershell
# Terminal 1 - Landing Page
cd C:\Users\1\Desktop\LingroChatApp\LingroChat\frontend\landing
npm run dev

# Terminal 2 - Dashboard
cd C:\Users\1\Desktop\LingroChatApp\LingroChat\frontend\dashboard
npm run dev

# Terminal 3 - Widget
cd C:\Users\1\Desktop\LingroChatApp\LingroChat\frontend\widget
npm run dev
```

## 🌐 Dostępne usługi

| Usługa | URL | Opis |
|--------|-----|------|
| **Backend API** | http://localhost:8081 | REST API + WebSocket |
| **Landing** | http://localhost:5173 | Strona główna, rejestracja |
| **Dashboard** | http://localhost:5174 | Panel agentów/adminów |
| **Widget** | http://localhost:5175 | Widget czatu dla klientów |
| **PostgreSQL** | localhost:5432 | Baza danych |
| **Redis** | localhost:6379 | Cache i Pub/Sub |

## 🏗️ Architektura

```
┌─────────────────────────────────────────────────────────┐
│                    FRONTEND (Vue 3)                     │
├─────────────┬─────────────────┬─────────────────────────┤
│   Landing   │    Dashboard    │         Widget          │
│  (port 5173)│   (port 5174)   │      (port 5175)        │
└──────┬──────┴────────┬────────┴────────────┬────────────┘
       │               │                     │
       └───────────────┼─────────────────────┘
                       │ HTTP/WebSocket
                       ▼
        ┌──────────────────────────────┐
        │     BACKEND (Spring Boot)    │
        │         (port 8081)          │
        └──────────────┬───────────────┘
                       │
          ┌────────────┴────────────┐
          ▼                         ▼
   ┌─────────────┐          ┌─────────────┐
   │ PostgreSQL  │          │    Redis    │
   │ (port 5432) │          │ (port 6379) │
   │   Docker    │          │   Docker    │
   └─────────────┘          └─────────────┘
```

## 📁 Struktura projektu

```
LingroChat/
├── src/main/java/pl/lingrochat/   # Backend (Spring Boot)
│   ├── config/                     # Konfiguracja (Security, WebSocket, Redis)
│   ├── controller/                 # Kontrolery REST i WebSocket
│   ├── entity/                     # Encje JPA
│   ├── redis/                      # Serwisy Redis (cache, pub/sub)
│   ├── repository/                 # Repozytoria JPA
│   ├── security/                   # JWT, filtry bezpieczeństwa
│   └── service/                    # Logika biznesowa
├── frontend/
│   ├── landing/                    # Strona główna, rejestracja
│   ├── dashboard/                  # Panel dla agentów/adminów
│   └── widget/                     # Widget czatu dla klientów
├── docker-compose.yml              # PostgreSQL + Redis
└── docs/                           # Dokumentacja
```

## 🔧 Komendy Docker

```powershell
# Uruchom infrastrukturę
docker-compose up -d

# Z narzędziami GUI (pgAdmin + Redis Commander)
docker-compose --profile tools up -d

# Sprawdź status
docker-compose ps

# Logi
docker-compose logs -f

# Zatrzymaj
docker-compose down

# Zatrzymaj i usuń dane
docker-compose down -v
```

## 🔐 Testowanie API

### 1. Rejestracja organizacji
```powershell
Invoke-WebRequest -Uri "http://localhost:8081/api/auth/register" `
  -Method POST -ContentType "application/json" `
  -Body '{"organizationName":"Test Firma","email":"admin@test.pl","password":"haslo123","firstName":"Jan","lastName":"Kowalski"}'
```

### 2. Logowanie
```powershell
Invoke-WebRequest -Uri "http://localhost:8081/api/auth/login" `
  -Method POST -ContentType "application/json" `
  -Body '{"email":"admin@test.pl","password":"haslo123"}'
```

## 📚 Dokumentacja

- [Konfiguracja Redis](docs/REDIS_SETUP.md)

## 🛠️ Technologie

- **Backend:** Spring Boot 3.4, Java 25 (Oracle OpenJDK 25.0.1), WebSocket (STOMP)
- **Frontend:** Vue 3, TypeScript, Vite
- **Baza danych:** PostgreSQL 15 (Docker)
- **Cache/Pub-Sub:** Redis 7 (Docker)
