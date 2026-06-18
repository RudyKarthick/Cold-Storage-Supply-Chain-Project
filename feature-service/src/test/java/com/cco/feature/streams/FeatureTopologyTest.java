package com.cco.feature.streams;

import com.cco.feature.config.FeatureProperties;
import com.cco.feature.domain.model.FeatureVector;
import com.cco.feature.domain.model.ValidatedReading;
import com.cco.feature.domain.service.FeatureComputation;
import com.cco.feature.support.FakeToleranceLookup;
import com.cco.feature.support.ReadingFixtures;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.TopologyTestDriver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class FeatureTopologyTest {

    @TempDir
    Path stateDir;

    @Test
    void topologyProducesFeatureVectorForValidatedTelemetry() {
        try (var driver = testDriver()) {
            var input = inputTopic(driver);
            var output = outputTopic(driver);

            input.pipeInput("container-1", ReadingFixtures.reading(
                    "batch-1", "container-1", Instant.parse("2026-06-11T10:00:00Z"), 2.0, 80.0, false, 1));

            var record = output.readKeyValue();

            assertThat(record.key).isEqualTo("batch-1");
            assertThat(record.value.batchId()).isEqualTo("batch-1");
            assertThat(record.value.containerId()).isEqualTo("container-1");
            assertThat(record.value.rollingTemperatureMean()).isEqualTo(2.0);
        }
    }

    @Test
    void topologyUpdatesAggregationAfterMultipleReadings() {
        try (var driver = testDriver()) {
            var input = inputTopic(driver);
            var output = outputTopic(driver);

            input.pipeInput("container-1", ReadingFixtures.reading(
                    "batch-1", "container-1", Instant.parse("2026-06-11T10:00:00Z"), 2.0, 80.0, false, 1));
            input.pipeInput("container-1", ReadingFixtures.reading(
                    "batch-1", "container-1", Instant.parse("2026-06-11T11:00:00Z"), 8.0, 90.0, true, 2));

            output.readKeyValue();
            var second = output.readKeyValue();

            assertThat(second.key).isEqualTo("batch-1");
            assertThat(second.value.rollingTemperatureMean()).isEqualTo(5.0);
            assertThat(second.value.rollingTemperatureVariance()).isEqualTo(9.0);
            assertThat(second.value.excursionCount()).isEqualTo(1);
            assertThat(second.value.excursionMagnitudeCelsius()).isEqualTo(4.0);
            assertThat(second.value.cumulativeDegreeHours()).isEqualTo(4.0);
            assertThat(second.value.humidityDeviation()).isEqualTo(5.0);
            assertThat(second.value.doorOpenEvents()).isEqualTo(1);
            assertThat(second.value.timeInTransit()).isEqualTo(java.time.Duration.ofHours(1));
        }
    }

    @Test
    void topologyFallsBackToContainerKeyWhenBatchIdIsMissing() {
        try (var driver = testDriver()) {
            var input = inputTopic(driver);
            var output = outputTopic(driver);

            input.pipeInput("container-1", ReadingFixtures.reading(
                    null, "container-1", Instant.parse("2026-06-11T10:00:00Z"), 2.0, 85.0, false, 1));

            var record = output.readKeyValue();

            assertThat(record.key).isEqualTo("container-1");
            assertThat(record.value.batchId()).isEqualTo("container-1");
            assertThat(record.value.containerId()).isEqualTo("container-1");
            assertThat(record.value.rollingTemperatureVariance()).isZero();
            assertThat(record.value.cumulativeDegreeHours()).isZero();
        }
    }

    @Test
    void topologyEmitsLogicallyCorrectVectorAfterOutOfOrderReading() {
        try (var driver = testDriver()) {
            var input = inputTopic(driver);
            var output = outputTopic(driver);

            input.pipeInput("container-1", ReadingFixtures.reading(
                    "batch-1", "container-1", Instant.parse("2026-06-11T10:00:00Z"), 8.0, 85.0, false, 1));
            input.pipeInput("container-1", ReadingFixtures.reading(
                    "batch-1", "container-1", Instant.parse("2026-06-11T11:00:00Z"), 8.0, 85.0, true, 2));
            input.pipeInput("container-1", ReadingFixtures.reading(
                    "batch-1", "container-1", Instant.parse("2026-06-11T10:30:00Z"), 2.0, 100.0, false, 3));

            output.readKeyValue();
            output.readKeyValue();
            var third = output.readKeyValue();

            assertThat(third.value.rollingTemperatureMean()).isEqualTo(6.0);
            assertThat(third.value.rollingTemperatureVariance()).isCloseTo(8.0, within(1.0e-9));
            assertThat(third.value.excursionCount()).isEqualTo(2);
            assertThat(third.value.excursionMagnitudeCelsius()).isEqualTo(8.0);
            assertThat(third.value.cumulativeDegreeHours()).isEqualTo(4.0);
            assertThat(third.value.humidityDeviation()).isEqualTo(5.0);
            assertThat(third.value.doorOpenEvents()).isEqualTo(1);
            assertThat(third.value.timeInTransit()).isEqualTo(java.time.Duration.ofHours(1));
            assertThat(third.value.asOf()).isEqualTo(Instant.parse("2026-06-11T11:00:00Z"));
        }
    }

    private TopologyTestDriver testDriver() {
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
        streamsProperties.put(org.apache.kafka.streams.StreamsConfig.APPLICATION_ID_CONFIG, "feature-topology-test");
        streamsProperties.put(org.apache.kafka.streams.StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "dummy:9092");
        streamsProperties.put(org.apache.kafka.streams.StreamsConfig.STATE_DIR_CONFIG, stateDir.toString());
        streamsProperties.put(org.apache.kafka.streams.StreamsConfig.DEFAULT_KEY_SERDE_CLASS_CONFIG, Serdes.StringSerde.class);
        streamsProperties.put(org.apache.kafka.streams.StreamsConfig.DEFAULT_VALUE_SERDE_CLASS_CONFIG, Serdes.StringSerde.class);
        return new TopologyTestDriver(builder.build(), streamsProperties);
    }

    private org.apache.kafka.streams.TestInputTopic<String, ValidatedReading> inputTopic(TopologyTestDriver driver) {
        return driver.createInputTopic(
                "reefer.telemetry.validated",
                Serdes.String().serializer(),
                new JsonSerde<>(ValidatedReading.class).serializer()
        );
    }

    private org.apache.kafka.streams.TestOutputTopic<String, FeatureVector> outputTopic(TopologyTestDriver driver) {
        return driver.createOutputTopic(
                "reefer.features",
                Serdes.String().deserializer(),
                new JsonSerde<>(FeatureVector.class).deserializer()
        );
    }
}
