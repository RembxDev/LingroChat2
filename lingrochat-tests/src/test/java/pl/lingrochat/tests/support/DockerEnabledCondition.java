package pl.lingrochat.tests.support;

import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.testcontainers.DockerClientFactory;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Duration;

/**
 * JUnit 5 condition dla testów integracyjnych.
 *
 * Domyślnie wymaga poprawnego połączenia Testcontainers z Docker daemonem.
 * Jeśli LINGRO_USE_LOCAL_INFRA=true, nie używa Testcontainers i sprawdza tylko,
 * czy lokalny Postgres oraz Redis z docker-compose są dostępne na portach TCP.
 */
public class DockerEnabledCondition implements ExecutionCondition {

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
        if (TestRuntimeMode.useLocalInfra()) {
            return localInfraAvailable();
        }

        try {
            boolean available = DockerClientFactory.instance().isDockerAvailable();
            return available
                    ? ConditionEvaluationResult.enabled("Docker dostępny")
                    : ConditionEvaluationResult.disabled("Docker niedostępny - test IT pominięty");
        } catch (Throwable t) {
            return ConditionEvaluationResult.disabled(
                    "Docker niedostępny (" + t.getClass().getSimpleName() + ") - test IT pominięty");
        }
    }

    private ConditionEvaluationResult localInfraAvailable() {
        String pgHost = TestRuntimeMode.envOrProperty("LINGRO_TEST_POSTGRES_HOST", "localhost");
        int pgPort = Integer.parseInt(TestRuntimeMode.envOrProperty("LINGRO_TEST_POSTGRES_PORT", "5432"));
        String redisHost = TestRuntimeMode.envOrProperty("LINGRO_TEST_REDIS_HOST", "localhost");
        int redisPort = Integer.parseInt(TestRuntimeMode.envOrProperty("LINGRO_TEST_REDIS_PORT", "6379"));

        if (!isPortOpen(pgHost, pgPort)) {
            return ConditionEvaluationResult.disabled(
                    "LINGRO_USE_LOCAL_INFRA=true, ale PostgreSQL nie odpowiada na " + pgHost + ":" + pgPort);
        }
        if (!isPortOpen(redisHost, redisPort)) {
            return ConditionEvaluationResult.disabled(
                    "LINGRO_USE_LOCAL_INFRA=true, ale Redis nie odpowiada na " + redisHost + ":" + redisPort);
        }
        return ConditionEvaluationResult.enabled("Lokalna infrastruktura docker-compose dostępna");
    }

    private boolean isPortOpen(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), (int) Duration.ofSeconds(2).toMillis());
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }
}

