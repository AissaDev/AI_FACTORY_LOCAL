package io.aifactorylocal.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "io.aifactorylocal")
public class AiFactoryLocalApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiFactoryLocalApplication.class, args);
    }
}
