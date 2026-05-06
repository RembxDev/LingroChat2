package pl.lingrochat.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = {
        "pl.lingrochat.app",
        "pl.lingrochat.api",
        "pl.lingrochat.security",
        "pl.lingrochat.infra.jpa",
        "pl.lingrochat.infra.redis",
        "pl.lingrochat.core"
})
@EnableScheduling
public class LingroChatApplication {

    public static void main(String[] args) {
        SpringApplication.run(LingroChatApplication.class, args);
    }
}
