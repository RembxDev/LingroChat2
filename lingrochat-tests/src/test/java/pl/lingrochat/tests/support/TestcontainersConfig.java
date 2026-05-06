package pl.lingrochat.tests.support;

import com.redis.testcontainers.RedisContainer;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Współdzielone źródło konfiguracji Postgres + Redis dla testów integracyjnych.
 *
 * Domyślnie używa Testcontainers. Po ustawieniu LINGRO_USE_LOCAL_INFRA=true
 * używa usług uruchomionych z docker-compose.yml: PostgreSQL localhost:5432
 * i Redis localhost:6379. W trybie lokalnym baza lingro_chat_test jest tworzona
 * automatycznie, żeby testy nie dotykały bazy aplikacyjnej lingro_chat.
 */
public final class TestcontainersConfig {

    private static final boolean LOCAL_INFRA = TestRuntimeMode.useLocalInfra();

    public static final PostgreSQLContainer<?> POSTGRES = LOCAL_INFRA ? null :
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"))
                    .withDatabaseName("lingro_chat_test")
                    .withUsername("test")
                    .withPassword("test")
                    .withReuse(true);

    public static final RedisContainer REDIS = LOCAL_INFRA ? null :
            new RedisContainer(DockerImageName.parse("redis:7-alpine"))
                    .withReuse(true);

    static {
        if (LOCAL_INFRA) {
            ensureLocalTestDatabaseExists();
        } else {
            POSTGRES.start();
            REDIS.start();
        }
    }

    private TestcontainersConfig() {}

    /**
     * Wstrzykuje dynamiczne właściwości z kontenerów do kontekstu Springa.
     * Użycie:
     * <pre>
     * &#64;DynamicPropertySource
     * static void registerProps(DynamicPropertyRegistry reg) {
     *     TestcontainersConfig.registerProperties(reg);
     * }
     * </pre>
     */
    public static void registerProperties(DynamicPropertyRegistry registry) {
        if (LOCAL_INFRA) {
            registry.add("spring.datasource.url", () -> localPostgresJdbcUrl("lingro_chat_test"));
            registry.add("spring.datasource.username", () -> localPostgresUser());
            registry.add("spring.datasource.password", () -> localPostgresPassword());
            registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");

            registry.add("spring.data.redis.host", () -> TestRuntimeMode.envOrProperty("LINGRO_TEST_REDIS_HOST", "localhost"));
            registry.add("spring.data.redis.port", () -> Integer.parseInt(TestRuntimeMode.envOrProperty("LINGRO_TEST_REDIS_PORT", "6379")));
            return;
        }

        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");

        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
    }

    private static void ensureLocalTestDatabaseExists() {
        try (var connection = DriverManager.getConnection(
                localPostgresJdbcUrl("postgres"), localPostgresUser(), localPostgresPassword());
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE DATABASE lingro_chat_test");
        } catch (SQLException e) {
            // 42P04 = duplicate_database. To normalne przy kolejnym uruchomieniu testów.
            if (!"42P04".equals(e.getSQLState())) {
                throw new IllegalStateException("Nie można przygotować lokalnej bazy testowej lingro_chat_test", e);
            }
        }
    }

    private static String localPostgresJdbcUrl(String database) {
        String host = TestRuntimeMode.envOrProperty("LINGRO_TEST_POSTGRES_HOST", "localhost");
        String port = TestRuntimeMode.envOrProperty("LINGRO_TEST_POSTGRES_PORT", "5432");
        return "jdbc:postgresql://" + host + ":" + port + "/" + database;
    }

    private static String localPostgresUser() {
        return TestRuntimeMode.envOrProperty("LINGRO_TEST_POSTGRES_USER", "postgres");
    }

    private static String localPostgresPassword() {
        return TestRuntimeMode.envOrProperty("LINGRO_TEST_POSTGRES_PASSWORD", "postgres");
    }
}

