package com.cco.bff;

import com.cco.bff.config.BffProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(BffProperties.class)
public class ConsoleBffApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConsoleBffApplication.class, args);
    }
}
