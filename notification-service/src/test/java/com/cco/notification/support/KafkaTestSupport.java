package com.cco.notification.support;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.kafka.KafkaConnectionDetails;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
public class KafkaTestSupport {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String bootstrapServers;

    public KafkaTestSupport(KafkaTemplate<String, Object> kafkaTemplate,
                            ObjectProvider<KafkaConnectionDetails> connectionDetails,
                            @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers) {
        this.kafkaTemplate = kafkaTemplate;
        KafkaConnectionDetails details = connectionDetails.getIfAvailable();
        this.bootstrapServers = details == null || details.getConsumer().getBootstrapServers().isEmpty()
                ? bootstrapServers
                : String.join(",", details.getConsumer().getBootstrapServers());
    }

    public void send(String topic, String key, Object value) throws Exception {
        kafkaTemplate.send(topic, key, value).get(5, TimeUnit.SECONDS);
    }

    public KafkaConsumer<String, String> stringConsumer() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "notification-it-" + UUID.randomUUID());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        return new KafkaConsumer<>(props);
    }

    public List<String> pollValuesContainingForFullDuration(KafkaConsumer<String, String> consumer,
                                                            String topic,
                                                            String expectedText,
                                                            Duration timeout) {
        consumer.subscribe(List.of(topic));
        List<String> matches = new ArrayList<>();
        long deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            Duration remaining = Duration.ofNanos(deadline - System.nanoTime());
            Duration pollTimeout = remaining.compareTo(Duration.ofMillis(250)) < 0 ? remaining : Duration.ofMillis(250);
            if (pollTimeout.isNegative() || pollTimeout.isZero()) {
                break;
            }
            var records = consumer.poll(pollTimeout);
            for (var record : records) {
                if (record.value() != null && record.value().contains(expectedText)) {
                    matches.add(record.value());
                }
            }
        }
        return matches;
    }
}
