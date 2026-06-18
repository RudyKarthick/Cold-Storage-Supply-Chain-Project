package com.cco.feature.integration;

import com.cco.feature.config.FeatureProperties;
import com.cco.feature.domain.model.FeatureVector;
import com.cco.feature.domain.model.ValidatedReading;
import com.cco.feature.domain.service.FeatureComputation;
import com.cco.feature.streams.FeatureTopology;
import com.cco.feature.streams.JsonSerde;
import com.cco.feature.streams.TelemetryKeyMapper;
import com.cco.feature.support.FakeToleranceLookup;
import com.cco.feature.support.ReadingFixtures;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TopologyTestDriver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

class FeaturePipelineIT {

    @TempDir
    Path stateDir;

    @Test
    void validatedTelemetryProducesFeatureVectorThroughStreamsPipeline() {
        var properties = new FeatureProperties();
        var builder = new StreamsBuilder();
        new FeatureTopology().build(
                builder,
                properties,
                new FakeToleranceLookup(),
                new TelemetryKeyMapper(),
                new FeatureComputation()
        );

        Properties streamsProperties = new Properties();
        streamsProperties.put(StreamsConfig.APPLICATION_ID_CONFIG, "feature-pipeline-it");
        streamsProperties.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "dummy:9092");
        streamsProperties.put(StreamsConfig.STATE_DIR_CONFIG, stateDir.toString());
        streamsProperties.put(StreamsConfig.DEFAULT_KEY_SERDE_CLASS_CONFIG, Serdes.StringSerde.class);
        streamsProperties.put(StreamsConfig.DEFAULT_VALUE_SERDE_CLASS_CONFIG, Serdes.StringSerde.class);

        try (var driver = new TopologyTestDriver(builder.build(), streamsProperties)) {
            var input = driver.createInputTopic(
                    "reefer.telemetry.validated",
                    Serdes.String().serializer(),
                    new JsonSerde<>(ValidatedReading.class).serializer()
            );
            var output = driver.createOutputTopic(
                    "reefer.features",
                    Serdes.String().deserializer(),
                    new JsonSerde<>(FeatureVector.class).deserializer()
            );

            input.pipeInput("container-1", ReadingFixtures.reading(
                    "batch-1", "container-1", Instant.parse("2026-06-11T10:00:00Z"), 2.0, 85.0, false, 1));
            input.pipeInput("container-1", ReadingFixtures.reading(
                    "batch-1", "container-1", Instant.parse("2026-06-11T11:00:00Z"), 6.0, 85.0, false, 2));

            output.readKeyValue();
            var feature = output.readValue();

            assertThat(feature.batchId()).isEqualTo("batch-1");
            assertThat(feature.rollingTemperatureMean()).isEqualTo(4.0);
            assertThat(feature.excursionCount()).isEqualTo(1);
            assertThat(feature.cumulativeDegreeHours()).isEqualTo(2.0);
        }
    }
}
