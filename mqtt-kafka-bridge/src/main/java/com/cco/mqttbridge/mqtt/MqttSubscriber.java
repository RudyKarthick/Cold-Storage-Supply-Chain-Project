package com.cco.mqttbridge.mqtt;

import com.cco.mqttbridge.config.BridgeProperties;
import com.cco.mqttbridge.domain.model.BridgeKey;
import com.cco.mqttbridge.domain.model.RawMqttMessage;
import com.cco.mqttbridge.domain.service.BridgeService;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

@Component
public class MqttSubscriber implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(MqttSubscriber.class);

    private final MqttClient mqttClient;
    private final MqttConnectOptions connectOptions;
    private final BridgeProperties properties;
    private final TopicParser topicParser;
    private final BridgeService bridgeService;
    private volatile boolean running;

    public MqttSubscriber(MqttClient mqttClient,
                          MqttConnectOptions connectOptions,
                          BridgeProperties properties,
                          TopicParser topicParser,
                          BridgeService bridgeService) {
        this.mqttClient = mqttClient;
        this.connectOptions = connectOptions;
        this.properties = properties;
        this.topicParser = topicParser;
        this.bridgeService = bridgeService;
    }

    @Override
    public void start() {
        if (running) {
            return;
        }
        mqttClient.setCallback(callback());
        try {
            mqttClient.connect(connectOptions);
            subscribe(false);
            running = true;
        } catch (MqttException ex) {
            throw new MqttSubscriberException("Failed to start MQTT subscriber", ex);
        }
    }

    @Override
    public void stop() {
        try {
            if (mqttClient.isConnected()) {
                mqttClient.disconnect();
            }
        } catch (MqttException ex) {
            log.warn("Failed to disconnect MQTT client", ex);
        } finally {
            running = false;
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    private MqttCallbackExtended callback() {
        return new MqttCallbackExtended() {
            @Override
            public void connectComplete(boolean reconnect, String serverURI) {
                if (!reconnect) {
                    return;
                }
                try {
                    subscribe(true);
                } catch (MqttException ex) {
                    running = false;
                    log.error("Failed to resubscribe after MQTT reconnect brokerUri={}",
                            properties.getBrokerUri(), ex);
                }
            }

            @Override
            public void connectionLost(Throwable cause) {
                running = false;
                log.warn("MQTT connection lost brokerUri={} automaticReconnect=true",
                        properties.getBrokerUri(), cause);
            }

            @Override
            public void messageArrived(String topic, MqttMessage message) {
                BridgeKey bridgeKey = topicParser.parse(topic);
                RawMqttMessage raw = new RawMqttMessage(
                        bridgeKey.containerId(),
                        topic,
                        message.getPayload(),
                        message.getId(),
                        bridgeKey
                );
                bridgeService.handle(raw);
            }

            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {
                // This service only subscribes to MQTT; outbound delivery completion is not used.
            }
        };
    }

    private void subscribe(boolean reconnect) throws MqttException {
        mqttClient.subscribe(properties.getTopicPattern(), properties.getMqttQos());
        running = true;
        log.info("subscribed to MQTT topicPattern={} brokerUri={} reconnect={}",
                properties.getTopicPattern(), properties.getBrokerUri(), reconnect);
    }
}
