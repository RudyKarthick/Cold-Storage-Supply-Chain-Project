package com.cco.mqttbridge.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "cco.mqtt-bridge")
public class BridgeProperties {

    @NotBlank
    private String brokerUri = "tcp://localhost:1883";

    @NotBlank
    private String clientId = "mqtt-kafka-bridge";

    @NotBlank
    private String topicPattern = "reefer/+/+/telemetry";

    @NotBlank
    private String rawTopic = "reefer.telemetry.raw";

    @NotNull
    private Duration dedupTtl = Duration.ofMinutes(10);

    @NotNull
    private Duration reconnectInitialBackoff = Duration.ofSeconds(1);

    @NotNull
    private Duration reconnectMaxBackoff = Duration.ofSeconds(30);

    @NotNull
    private Duration kafkaSendTimeout = Duration.ofSeconds(5);

    @Positive
    private int mqttQos = 1;

    public String getBrokerUri() {
        return brokerUri;
    }

    public void setBrokerUri(String brokerUri) {
        this.brokerUri = brokerUri;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getTopicPattern() {
        return topicPattern;
    }

    public void setTopicPattern(String topicPattern) {
        this.topicPattern = topicPattern;
    }

    public String getRawTopic() {
        return rawTopic;
    }

    public void setRawTopic(String rawTopic) {
        this.rawTopic = rawTopic;
    }

    public Duration getDedupTtl() {
        return dedupTtl;
    }

    public void setDedupTtl(Duration dedupTtl) {
        this.dedupTtl = dedupTtl;
    }

    public Duration getReconnectInitialBackoff() {
        return reconnectInitialBackoff;
    }

    public void setReconnectInitialBackoff(Duration reconnectInitialBackoff) {
        this.reconnectInitialBackoff = reconnectInitialBackoff;
    }

    public Duration getReconnectMaxBackoff() {
        return reconnectMaxBackoff;
    }

    public void setReconnectMaxBackoff(Duration reconnectMaxBackoff) {
        this.reconnectMaxBackoff = reconnectMaxBackoff;
    }

    public Duration getKafkaSendTimeout() {
        return kafkaSendTimeout;
    }

    public void setKafkaSendTimeout(Duration kafkaSendTimeout) {
        this.kafkaSendTimeout = kafkaSendTimeout;
    }

    public int getMqttQos() {
        return mqttQos;
    }

    public void setMqttQos(int mqttQos) {
        this.mqttQos = mqttQos;
    }
}
