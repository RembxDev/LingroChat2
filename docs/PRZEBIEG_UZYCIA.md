# LingroChat — Typowy Przebieg Użycia Aplikacji

> 📊 Diagram PlantUML: [przebieg-uzycia.puml](./przebieg-uzycia.puml)

## Schemat ogólny

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                         CYKL ŻYCIA APLIKACJI                                │
└─────────────────────────────────────────────────────────────────────────────┘

     ADMIN                        AGENT                        KLIENT
       │                            │                            │
       ▼                            │                            │
  [1. Rejestracja]                  │                            │
       │                            │                            │
       ▼                            │                            │
  [2. Konfiguracja]                 │                            │
       │                            │                            │
       ▼                            │                            │
  [3. Wygenerowanie                 │                            │
      API Key]                      │                            │
       │                            │                            │
       ▼                            │                            │
  [4. Osadzenie widgetu             │                            │
      na stronie sklepu]            │                            │
       │                            │                            │
       ▼                            ▼                            │
  [5. Dodanie agentów] ───────▶ [6. Logowanie]                   │
       │                            │                            │
       │                            ▼                            │
       │                       [7. Ustawienie                    │
       │                           statusu ONLINE]               │
       │                            │                            ▼
       │                            │                    [8. Otwarcie widgetu]
       │                            │                            │
       │                            │                            ▼
       │                            │                    [9. Napisanie
       │                            │                        wiadomości]
       │                            │                            │
       │                            ▼                            │
       │                       [10. Powiadomienie] ◀─────────────┘
       │                            │
       │                            ▼
       │                       [11. Przyjęcie rozmowy]
       │                            │
       │                            ▼
       │                       [12. Odpowiedź] ──────────────────▶ [13. Odczyt]
       │                            │                                  │
       │                            │◀─────────────────────────────────┘
       │                            │            (wymiana wiadomości)
       │                            ▼
       │                       [14. Zamknięcie rozmowy]
       │                            │                            │
       │                            │                            ▼
       │                            │                    [15. Ocena rozmowy]
       │                            │                            │
       ▼                            ▼                            ▼
  [16. Analiza statystyk] ◀──── [Dane] ◀─────────────────────────┘
```

---

## 👨‍💼 Perspektywa ADMINA

```
┌────────────────────────────────────────────────────────────────┐
│                    ADMIN — PEŁNY PRZEBIEG                      │
└────────────────────────────────────────────────────────────────┘

1️⃣ REJESTRACJA I LOGOWANIE
   ├─▶ Wejście na stronę główną (Landing Page)
   ├─▶ Rejestracja konta organizacji
   ├─▶ Weryfikacja e-mail (opcjonalnie)
   └─▶ Pierwsze logowanie do Dashboard

2️⃣ KONFIGURACJA ORGANIZACJI
   ├─▶ Ustawienie nazwy firmy
   ├─▶ Wybór koloru widgetu (branding)
   ├─▶ Konfiguracja wiadomości powitalnej
   └─▶ Ustawienie godzin pracy (opcjonalnie)

3️⃣ GENEROWANIE API KEY
   ├─▶ Przejście do sekcji "Ustawienia → Klucze API"
   ├─▶ Utworzenie nowego klucza
   ├─▶ (Opcjonalnie) Ustawienie dozwolonej domeny
   └─▶ Skopiowanie klucza do schowka

4️⃣ INSTALACJA WIDGETU
   ├─▶ Pobranie kodu embed (snippet JS)
   ├─▶ Wklejenie na stronę sklepu (przed </body>)
   ├─▶ Konfiguracja: apiKey + serverUrl
   └─▶ Test działania widgetu

5️⃣ ZARZĄDZANIE ZESPOŁEM
   ├─▶ Dodawanie agentów (e-mail + rola)
   ├─▶ Przypisywanie uprawnień
   ├─▶ Monitorowanie statusu agentów (online/offline)
   └─▶ Usuwanie/dezaktywacja kont

6️⃣ MONITORING I ANALITYKA
   ├─▶ Przegląd statystyk w czasie rzeczywistym
   ├─▶ Analiza czasu odpowiedzi
   ├─▶ Przegląd ocen klientów
   ├─▶ Eksport raportów
   └─▶ Identyfikacja trendów i problemów
```

---

## 👨‍💻 Perspektywa AGENTA

```
┌────────────────────────────────────────────────────────────────┐
│                   AGENT — PEŁNY PRZEBIEG                       │
└────────────────────────────────────────────────────────────────┘

1️⃣ ROZPOCZĘCIE PRACY
   ├─▶ Logowanie do Dashboard
   ├─▶ Ustawienie statusu na "Online"
   └─▶ Otwarcie widoku "Czaty"

2️⃣ OCZEKIWANIE NA ROZMOWY
   ├─▶ Widok kolejki oczekujących czatów
   ├─▶ Powiadomienie dźwiękowe/wizualne o nowej rozmowie
   └─▶ Podgląd informacji o kliencie (URL strony, przeglądarka)

3️⃣ PRZYJĘCIE ROZMOWY
   ├─▶ Kliknięcie "Przyjmij" przy wybranym czacie
   ├─▶ Automatyczne przypisanie do agenta
   └─▶ Zmiana statusu czatu: PENDING → ACTIVE

4️⃣ PROWADZENIE ROZMOWY
   ├─▶ Odczyt wiadomości klienta
   ├─▶ Pisanie odpowiedzi
   ├─▶ (Opcjonalnie) Wysyłanie załączników
   ├─▶ Widok "pisze..." gdy klient pisze
   └─▶ Historia rozmowy w jednym oknie

5️⃣ ZAKOŃCZENIE ROZMOWY
   ├─▶ Rozwiązanie problemu klienta
   ├─▶ Kliknięcie "Zakończ rozmowę"
   ├─▶ (Opcjonalnie) Dodanie notatki wewnętrznej
   └─▶ Zmiana statusu czatu: ACTIVE → CLOSED

6️⃣ ZAKOŃCZENIE PRACY
   ├─▶ Upewnienie się, że nie ma aktywnych czatów
   ├─▶ Ustawienie statusu na "Offline"
   └─▶ Wylogowanie
```

---

## 🛒 Perspektywa KLIENTA (Gość)

```
┌────────────────────────────────────────────────────────────────┐
│                   KLIENT — PEŁNY PRZEBIEG                      │
└────────────────────────────────────────────────────────────────┘

1️⃣ ODKRYCIE WIDGETU
   ├─▶ Przeglądanie strony sklepu
   ├─▶ Zauważenie ikonki czatu (prawy dolny róg)
   └─▶ Kliknięcie w ikonkę

2️⃣ OTWARCIE CZATU
   ├─▶ Widget rozsuwa się
   ├─▶ Wyświetlenie wiadomości powitalnej
   ├─▶ (Brak logowania — klient jest anonimowy)
   └─▶ Widok pola do wpisania wiadomości

3️⃣ ROZPOCZĘCIE ROZMOWY
   ├─▶ Wpisanie pytania/problemu
   ├─▶ Kliknięcie "Wyślij"
   ├─▶ Wiadomość trafia do systemu
   └─▶ Oczekiwanie na odpowiedź agenta

4️⃣ PROWADZENIE ROZMOWY
   ├─▶ Otrzymanie odpowiedzi od agenta
   ├─▶ Kontynuacja wymiany wiadomości
   ├─▶ Widok "Agent pisze..." gdy agent odpowiada
   ├─▶ (Opcjonalnie) Wysyłanie zdjęć produktu
   └─▶ Rozwiązanie problemu

5️⃣ ZAKOŃCZENIE ROZMOWY
   ├─▶ Agent lub klient kończy rozmowę
   ├─▶ Wyświetlenie pop-up z prośbą o ocenę
   ├─▶ Wybór liczby gwiazdek (1-5)
   ├─▶ (Opcjonalnie) Dodanie komentarza
   └─▶ Zamknięcie widgetu

6️⃣ POWRÓT DO ROZMOWY (OPCJONALNIE)
   ├─▶ Ponowne otwarcie widgetu
   ├─▶ Wyświetlenie historii poprzedniej rozmowy
   └─▶ Możliwość rozpoczęcia nowej rozmowy
```

---

## Diagram sekwencji (uproszczony)

```
  KLIENT                SYSTEM                 AGENT                 ADMIN
    │                     │                      │                     │
    │  [Otwiera widget]   │                      │                     │
    │────────────────────▶│                      │                     │
    │                     │  [Tworzy sesję]      │                     │
    │                     │─────────────────────▶│                     │
    │                     │                      │                     │
    │  [Pisze wiadomość]  │                      │                     │
    │────────────────────▶│                      │                     │
    │                     │  [Powiadomienie]     │                     │
    │                     │─────────────────────▶│                     │
    │                     │                      │                     │
    │                     │  [Agent przyjmuje]   │                     │
    │                     │◀─────────────────────│                     │
    │                     │                      │                     │
    │                     │  [Agent odpowiada]   │                     │
    │  [Otrzymuje odp.]   │◀─────────────────────│                     │
    │◀────────────────────│                      │                     │
    │                     │                      │                     │
    │     ... wymiana wiadomości ...             │                     │
    │                     │                      │                     │
    │                     │  [Agent kończy]      │                     │
    │  [Popup z oceną]    │◀─────────────────────│                     │
    │◀────────────────────│                      │                     │
    │                     │                      │                     │
    │  [Wysyła ocenę]     │                      │                     │
    │────────────────────▶│                      │                     │
    │                     │  [Zapisuje dane]     │  [Widzi w raportach]│
    │                     │─────────────────────────────────────────▶  │
    │                     │                      │                     │
```

---

## Podsumowanie kroków

| Etap | Admin | Agent | Klient |
|------|-------|-------|--------|
| **Setup** | Rejestracja, konfiguracja, API key | — | — |
| **Instalacja** | Embed widgetu na stronie | — | — |
| **Zespół** | Dodaje agentów | Loguje się | — |
| **Gotowość** | Monitoruje | Ustawia status Online | — |
| **Rozmowa** | — | Przyjmuje i odpowiada | Pisze pytanie |
| **Zakończenie** | — | Zamyka czat | Ocenia rozmowę |
| **Analiza** | Przegląda statystyki | — | — |

---

*Dokument przygotowany: Styczeń 2026*
