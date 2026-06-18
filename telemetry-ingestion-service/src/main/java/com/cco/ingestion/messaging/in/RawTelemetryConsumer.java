package com.cco.ingestion.messaging.in;

import com.cco.ingestion.domain.model.IngestionCommand;
import com.cco.ingestion.domain.service.IngestionService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Component
public class RawTelemetryConsumer {

    private final IngestionService ingestionService;

    public RawTelemetryConsumer(IngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @KafkaListener(topics = "${cco.kafka.topics.raw}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(ConsumerRecord<String, Object> record) {
        ingestionService.ingest(new IngestionCommand(
                record.value(),
                Instant.ofEpochMilli(record.timestamp()),
                correlationId(record)
        ));
    }

    private String correlationId(ConsumerRecord<String, Object> record) {
        Header header = record.headers().lastHeader("correlation-id");
        if (header != null) {
            return new String(header.value(), StandardCharsets.UTF_8);
        }
        return record.key();
    }
}
