package com.cco.deviceregistry;

import com.cco.deviceregistry.config.DeviceRegistryProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(DeviceRegistryProperties.class)
public class DeviceRegistryApplication {

    public static void main(String[] args) {
        SpringApplication.run(DeviceRegistryApplication.class, args);
    }
}
