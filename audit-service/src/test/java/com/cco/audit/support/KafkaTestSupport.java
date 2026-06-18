package com.cco.audit.support;

import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.kafka.KafkaConnectionDetails;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
public class KafkaTestSupport {

    private final String bootstrapServers;

    public KafkaTestSupport(ObjectProvider<KafkaConnectionDetails> connectionDetails,
                            @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers) {
        KafkaConnectionDetails details = connectionDetails.getIfAvailable();
        this.bootstrapServers = details == null || details.getProducer().getBootstrapServers().isEmpty()
                ? bootstrapServers
                : String.join(",", details.getProducer().getBootstrapServers());
    }

    public void send(String topic, String key, Object value) throws Exception {
        try (KafkaProducer<String, Object> producer = new KafkaProducer<>(producerProps())) {
            producer.send(new ProducerRecord<>(topic, key, value)).get(5, TimeUnit.SECONDS);
        }
    }

    private Map<String, Object> producerProps() {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
        props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        return props;
    }
}
