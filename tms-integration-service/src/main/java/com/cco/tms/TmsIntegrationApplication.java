package com.cco.tms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TmsIntegrationApplication {

    public static void main(String[] args) {
        SpringApplication.run(TmsIntegrationApplication.class, args);
    }
}
