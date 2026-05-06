-- LingroChat Database Update Script - Analytics Support
-- Uruchom ten skrypt w PostgreSQL aby zaktualizować bazę danych dla modułu analityki
-- Data: 2026-01-08

-- =====================================================
-- AKTUALIZACJA TABEL
-- =====================================================

-- Usuń kolumnę metadata z customers jeśli istnieje (nie jest używana w kodzie)
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_name = 'customers' AND column_name = 'metadata') THEN
        ALTER TABLE customers DROP COLUMN metadata;
        RAISE NOTICE 'Usunięto kolumnę metadata z tabeli customers';
    END IF;
END $$;

-- Dodaj kolumnę channel do chat_sessions jeśli nie istnieje
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_name = 'chat_sessions' AND column_name = 'channel') THEN
        ALTER TABLE chat_sessions ADD COLUMN channel VARCHAR(50) DEFAULT 'web';
    END IF;
END $$;

-- Dodaj kolumnę tags do chat_sessions jeśli nie istnieje
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_name = 'chat_sessions' AND column_name = 'tags') THEN
        ALTER TABLE chat_sessions ADD COLUMN tags VARCHAR(500);
    END IF;
END $$;

-- Dodaj kolumnę first_response_at do chat_sessions jeśli nie istnieje
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_name = 'chat_sessions' AND column_name = 'first_response_at') THEN
        ALTER TABLE chat_sessions ADD COLUMN first_response_at TIMESTAMP;
    END IF;
END $$;

-- Dodaj kolumnę rating do chat_sessions jeśli nie istnieje
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_name = 'chat_sessions' AND column_name = 'rating') THEN
        ALTER TABLE chat_sessions ADD COLUMN rating INTEGER CHECK (rating >= 1 AND rating <= 5);
    END IF;
END $$;

-- Dodaj kolumnę rating_comment do chat_sessions jeśli nie istnieje
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_name = 'chat_sessions' AND column_name = 'rating_comment') THEN
        ALTER TABLE chat_sessions ADD COLUMN rating_comment TEXT;
    END IF;
END $$;

-- =====================================================
-- DODATKOWE INDEKSY DLA ANALITYKI
-- =====================================================

-- Indeks na started_at dla zapytań analitycznych (filtrowanie po dacie)
CREATE INDEX IF NOT EXISTS idx_chat_sessions_started_at ON chat_sessions(started_at);

-- Indeks na organization_id i started_at razem dla lepszej wydajności zapytań analitycznych
CREATE INDEX IF NOT EXISTS idx_chat_sessions_org_started ON chat_sessions(organization_id, started_at);

-- Indeks na status i organization_id dla szybkiego liczenia statusów
CREATE INDEX IF NOT EXISTS idx_chat_sessions_org_status ON chat_sessions(organization_id, status);

-- Indeks na assigned_agent_id i created_at dla statystyk agentów
CREATE INDEX IF NOT EXISTS idx_chat_sessions_agent_started ON chat_sessions(assigned_agent_id, started_at);

-- Indeks na wiadomości dla analityki agentów
CREATE INDEX IF NOT EXISTS idx_messages_sender ON messages(sender_type, sender_id);

-- Indeks złożony dla messages - organizacja przez chat_session
CREATE INDEX IF NOT EXISTS idx_messages_session_created ON messages(chat_session_id, created_at);

-- Indeks na channel dla statystyk kanałów
CREATE INDEX IF NOT EXISTS idx_chat_sessions_channel ON chat_sessions(channel);

-- Indeks na rating dla statystyk satysfakcji
CREATE INDEX IF NOT EXISTS idx_chat_sessions_rating ON chat_sessions(rating) WHERE rating IS NOT NULL;

-- =====================================================
-- AKTUALIZACJA ISTNIEJĄCYCH DANYCH (opcjonalnie)
-- =====================================================

-- Ustaw domyślny channel na 'web' gdzie jest NULL
UPDATE chat_sessions SET channel = 'web' WHERE channel IS NULL;

-- =====================================================
-- WIDOKI DLA ANALITYKI (opcjonalne - dla lepszej wydajności)
-- =====================================================

-- Widok do szybkiego pobierania statystyk dziennych
CREATE OR REPLACE VIEW v_daily_chat_stats AS
SELECT
    organization_id,
    DATE(started_at) as chat_date,
    COUNT(*) as total_chats,
    COUNT(CASE WHEN status = 'CLOSED' THEN 1 END) as closed_chats,
    COUNT(CASE WHEN status = 'ACTIVE' THEN 1 END) as active_chats,
    COUNT(CASE WHEN status = 'PENDING' THEN 1 END) as pending_chats,
    AVG(EXTRACT(EPOCH FROM (first_response_at - started_at))) as avg_response_time_seconds,
    AVG(rating) as avg_rating
FROM chat_sessions
WHERE started_at IS NOT NULL
GROUP BY organization_id, DATE(started_at);

-- Widok do statystyk godzinowych
CREATE OR REPLACE VIEW v_hourly_chat_stats AS
SELECT
    organization_id,
    EXTRACT(HOUR FROM started_at) as chat_hour,
    COUNT(*) as total_chats,
    AVG(EXTRACT(EPOCH FROM (first_response_at - started_at))) as avg_wait_time_seconds
FROM chat_sessions
WHERE started_at IS NOT NULL
GROUP BY organization_id, EXTRACT(HOUR FROM started_at);

-- Widok do statystyk agentów
CREATE OR REPLACE VIEW v_agent_stats AS
SELECT
    u.id as agent_id,
    u.organization_id,
    u.first_name || ' ' || u.last_name as agent_name,
    u.avatar_url,
    COUNT(cs.id) as handled_chats,
    AVG(EXTRACT(EPOCH FROM (cs.first_response_at - cs.started_at))) as avg_response_time,
    AVG(cs.rating) as avg_rating,
    (SELECT COUNT(*) FROM messages m
     JOIN chat_sessions cs2 ON m.chat_session_id = cs2.id
     WHERE m.sender_type = 'AGENT' AND m.sender_id = u.id) as total_messages
FROM users u
LEFT JOIN chat_sessions cs ON cs.assigned_agent_id = u.id
GROUP BY u.id, u.organization_id, u.first_name, u.last_name, u.avatar_url;

-- =====================================================
-- FUNKCJE POMOCNICZE
-- =====================================================

-- Funkcja do obliczania percentyla
CREATE OR REPLACE FUNCTION percentile_cont_custom(arr DOUBLE PRECISION[], percentile DOUBLE PRECISION)
RETURNS DOUBLE PRECISION AS $$
DECLARE
    sorted_arr DOUBLE PRECISION[];
    n INTEGER;
    idx DOUBLE PRECISION;
    lower_idx INTEGER;
    upper_idx INTEGER;
    fraction DOUBLE PRECISION;
BEGIN
    IF arr IS NULL OR array_length(arr, 1) IS NULL THEN
        RETURN NULL;
    END IF;

    SELECT ARRAY_AGG(x ORDER BY x) INTO sorted_arr FROM unnest(arr) x;
    n := array_length(sorted_arr, 1);

    IF n = 1 THEN
        RETURN sorted_arr[1];
    END IF;

    idx := (n - 1) * percentile + 1;
    lower_idx := FLOOR(idx)::INTEGER;
    upper_idx := CEIL(idx)::INTEGER;
    fraction := idx - lower_idx;

    IF lower_idx = upper_idx THEN
        RETURN sorted_arr[lower_idx];
    END IF;

    RETURN sorted_arr[lower_idx] + fraction * (sorted_arr[upper_idx] - sorted_arr[lower_idx]);
END;
$$ LANGUAGE plpgsql IMMUTABLE;

-- =====================================================
-- KOMENTARZE
-- =====================================================

COMMENT ON VIEW v_daily_chat_stats IS 'Widok do szybkiego pobierania dziennych statystyk czatów';
COMMENT ON VIEW v_hourly_chat_stats IS 'Widok do analizy rozkładu godzinowego czatów';
COMMENT ON VIEW v_agent_stats IS 'Widok do statystyk wydajności agentów';

-- =====================================================
-- WERYFIKACJA
-- =====================================================

-- Sprawdź czy wszystkie kolumny istnieją
DO $$
DECLARE
    missing_cols TEXT := '';
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'chat_sessions' AND column_name = 'channel') THEN
        missing_cols := missing_cols || 'channel, ';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'chat_sessions' AND column_name = 'tags') THEN
        missing_cols := missing_cols || 'tags, ';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'chat_sessions' AND column_name = 'first_response_at') THEN
        missing_cols := missing_cols || 'first_response_at, ';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'chat_sessions' AND column_name = 'rating') THEN
        missing_cols := missing_cols || 'rating, ';
    END IF;

    IF missing_cols != '' THEN
        RAISE WARNING 'Brakujące kolumny: %', missing_cols;
    ELSE
        RAISE NOTICE 'Wszystkie wymagane kolumny istnieją.';
    END IF;
END $$;

-- Pokaż liczbę indeksów dla tabel analitycznych
SELECT
    schemaname,
    tablename,
    indexname
FROM pg_indexes
WHERE tablename IN ('chat_sessions', 'messages', 'customers', 'users')
ORDER BY tablename, indexname;

-- Komunikat końcowy
DO $$
BEGIN
    RAISE NOTICE 'Aktualizacja bazy danych dla modułu analityki zakończona pomyślnie!';
END $$;

