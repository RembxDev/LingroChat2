package pl.lingrochat.tests.support;

import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.DefaultResponseErrorHandler;
import org.springframework.web.client.RestTemplate;
import pl.lingrochat.app.LingroChatApplication;

import java.io.IOException;

/**
 * Bazowa klasa dla testów integracyjnych:
 * - uruchamia pełen kontekst Spring Boot (LingroChatApplication) na losowym porcie
 * - z PostgreSQL i Redis na Testcontainers
 * - z profilem "test"
 * - pomijana automatycznie, jeśli Docker nie jest dostępny
 *
 * Spring Boot 4.0 usunął TestRestTemplate, więc używamy RestTemplate z wyłączonym
 * domyślnym error-handlerem (nie rzuca przy 4xx/5xx - pozwala na asercje statusów).
 */
@SpringBootTest(
        classes = LingroChatApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@ActiveProfiles("test")
@Import(TestSupportConfig.class)
@ExtendWith(DockerEnabledCondition.class)
public abstract class AbstractIntegrationTest {

    @LocalServerPort
    protected int port;

    protected final RestTemplate restTemplate = buildRestTemplate();

    @Autowired
    protected TestFixtures fixtures;

    @DynamicPropertySource
    static void registerContainerProperties(DynamicPropertyRegistry registry) {
        TestcontainersConfig.registerProperties(registry);
    }

    protected String url(String path) {
        return "http://localhost:" + port + path;
    }

    private static RestTemplate buildRestTemplate() {
        RestTemplate rt = new RestTemplate();
        // Wyłącz rzucanie wyjątków dla 4xx/5xx — testy same weryfikują kody.
        rt.setErrorHandler(new DefaultResponseErrorHandler() {
            @Override
            public boolean hasError(ClientHttpResponse response) throws IOException {
                return false;
            }
        });
        return rt;
    }
}

