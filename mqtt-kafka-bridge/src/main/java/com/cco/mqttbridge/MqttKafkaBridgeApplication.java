package com.cco.mqttbridge;

import com.cco.mqttbridge.config.BridgeProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(BridgeProperties.class)
public class MqttKafkaBridgeApplication {

    public static void main(String[] args) {
        SpringApplication.run(MqttKafkaBridgeApplication.class, args);
    }
}
