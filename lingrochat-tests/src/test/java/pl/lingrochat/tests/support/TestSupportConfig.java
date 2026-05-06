package pl.lingrochat.tests.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Konfiguracja testowa rejestrująca beany pomocnicze (np. {@link TestFixtures}).
 * Importowana w klasach IT przez {@code @Import(TestSupportConfig.class)}.
 */
@TestConfiguration
public class TestSupportConfig {

    @Bean
    public TestFixtures testFixtures() {
        return new TestFixtures();
    }
}

