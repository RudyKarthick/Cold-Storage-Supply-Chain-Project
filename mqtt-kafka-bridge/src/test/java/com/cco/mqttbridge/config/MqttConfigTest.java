package com.cco.mqttbridge.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MqttConfigTest {

    @Test
    void enablesPahoAutomaticReconnectForBrokerDrops() {
        var options = new MqttConfig().mqttConnectOptions();

        assertThat(options.isAutomaticReconnect()).isTrue();
        assertThat(options.isCleanSession()).isFalse();
    }
}
