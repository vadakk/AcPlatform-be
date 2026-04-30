package com.acplatform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan(basePackages = "com.acplatform.config")
public class AcPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(AcPlatformApplication.class, args);
    }
}
