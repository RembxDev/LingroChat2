package pl.lingrochat.tests.support;

/**
 * Centralna konfiguracja trybu uruchamiania testów integracyjnych.
 *
 * <p>Domyślnie testy IT używają Testcontainers. Jeśli Docker daemon jest uruchomiony,
 * ale Testcontainers nie potrafi się z nim połączyć przez named pipe Docker Desktop,
 * ustaw {@code LINGRO_USE_LOCAL_INFRA=true}. Wtedy testy użyją lokalnie wystawionych
 * usług z {@code docker-compose.yml}: PostgreSQL na localhost:5432 i Redis na localhost:6379.</p>
 */
public final class TestRuntimeMode {

    public static final String USE_LOCAL_INFRA = "LINGRO_USE_LOCAL_INFRA";

    private TestRuntimeMode() {
    }

    public static boolean useLocalInfra() {
        return isTruthy(System.getenv(USE_LOCAL_INFRA)) || isTruthy(System.getProperty(USE_LOCAL_INFRA));
    }

    public static String envOrProperty(String name, String defaultValue) {
        String property = System.getProperty(name);
        if (property != null && !property.isBlank()) {
            return property;
        }
        String env = System.getenv(name);
        if (env != null && !env.isBlank()) {
            return env;
        }
        return defaultValue;
    }

    private static boolean isTruthy(String value) {
        return value != null && (value.equalsIgnoreCase("true") || value.equals("1") || value.equalsIgnoreCase("yes"));
    }
}

