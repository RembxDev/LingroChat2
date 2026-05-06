# Architektura Wysokopoziomowa - LingroChat

## Diagram Architektury

```mermaid
flowchart TB
    subgraph Client["🖥️ Klient (Przeglądarka)"]
        UI["Blazor Server UI"]
    end

    subgraph Presentation["📱 Warstwa Prezentacji"]
        Pages["Strony Razor<br/>• Chat.razor<br/>• Settings.razor<br/>• History.razor"]
        Components["Komponenty<br/>• MessageBubble<br/>• ChatInput<br/>• ConversationList"]
        Layouts["Layouty<br/>• MainLayout"]
    end

    subgraph Application["⚙️ Warstwa Aplikacji"]
        ChatOrch["ChatOrchestrator<br/>━━━━━━━━━━━━<br/>Orkiestracja czatu"]
        UserSettings["UserSettingsService<br/>━━━━━━━━━━━━<br/>Ustawienia użytkownika"]
        ConvService["ConversationService<br/>━━━━━━━━━━━━<br/>Zarządzanie konwersacjami"]
    end

    subgraph Domain["🏛️ Warstwa Domeny"]
        Entities["Encje<br/>• Conversation<br/>• Message<br/>• UserSettings"]
        DTOs["DTO<br/>• ChatRequest/Response<br/>• MessageDto<br/>• ConversationDto"]
    end

    subgraph Infrastructure["🔧 Warstwa Infrastruktury"]
        subgraph External["Integracje Zewnętrzne"]
            OpenAI["OpenAI Client<br/>━━━━━━━━━━━━<br/>GPT API"]
        end
        
        subgraph Persistence["Persystencja"]
            DbContext["LingroChatDbContext"]
            Repos["Repozytoria<br/>• ConversationRepository<br/>• MessageRepository"]
        end
    end

    subgraph ExternalServices["☁️ Serwisy Zewnętrzne"]
        OpenAIAPI["OpenAI API<br/>GPT-4 / GPT-3.5"]
    end

    subgraph Database["💾 Baza Danych"]
        SQLite[(SQLite<br/>lingrochat.db)]
    end

    %% Połączenia
    Client <-->|SignalR| UI
    UI --> Pages
    UI --> Components
    UI --> Layouts
    
    Pages --> ChatOrch
    Pages --> UserSettings
    Pages --> ConvService
    
    ChatOrch --> OpenAI
    ChatOrch --> ConvService
    UserSettings --> Repos
    ConvService --> Repos
    
    OpenAI -->|HTTP/REST| OpenAIAPI
    Repos --> DbContext
    DbContext --> SQLite
    
    ChatOrch --> Entities
    ChatOrch --> DTOs
    ConvService --> Entities
```

## Opis Warstw

### 1. Warstwa Prezentacji (Presentation Layer)
- **Technologia**: Blazor Server z Razor Components
- **Odpowiedzialność**: Interfejs użytkownika, obsługa interakcji
- **Komponenty kluczowe**:
  - `Chat.razor` - główny widok czatu
  - `Settings.razor` - konfiguracja użytkownika
  - `MessageBubble.razor` - wyświetlanie wiadomości

### 2. Warstwa Aplikacji (Application Layer)
- **Odpowiedzialność**: Logika biznesowa, orkiestracja
- **Serwisy kluczowe**:
  - `ChatOrchestrator` - koordynacja procesu czatu z AI
  - `UserSettingsService` - zarządzanie preferencjami
  - `ConversationService` - CRUD konwersacji

### 3. Warstwa Domeny (Domain Layer)
- **Odpowiedzialność**: Encje biznesowe, modele danych
- **Encje**: `Conversation`, `Message`, `UserSettings`
- **DTO**: Obiekty transferu danych między warstwami

### 4. Warstwa Infrastruktury (Infrastructure Layer)
- **Odpowiedzialność**: Integracje zewnętrzne, persystencja
- **Komponenty**:
  - `OpenAI Client` - komunikacja z API OpenAI
  - `DbContext` - Entity Framework Core
  - Repozytoria - abstrakcja dostępu do danych

## Przepływ Danych

```mermaid
sequenceDiagram
    participant U as Użytkownik
    participant B as Blazor UI
    participant CO as ChatOrchestrator
    participant OAI as OpenAI Client
    participant DB as Database

    U->>B: Wysyła wiadomość
    B->>CO: ProcessMessage()
    CO->>DB: Zapisz wiadomość użytkownika
    CO->>OAI: SendChatRequest()
    OAI-->>CO: Odpowiedź AI (streaming)
    CO->>DB: Zapisz odpowiedź AI
    CO-->>B: Zwróć odpowiedź
    B-->>U: Wyświetl odpowiedź
```

## Technologie

| Warstwa | Technologia |
|---------|-------------|
| Frontend | Blazor Server, Razor Components |
| Backend | ASP.NET Core 8.0 |
| ORM | Entity Framework Core |
| Baza danych | SQLite |
| AI | OpenAI API (GPT) |
| Komunikacja | SignalR (real-time) |
