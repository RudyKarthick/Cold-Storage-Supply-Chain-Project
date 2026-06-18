package com.cco.feature.streams;

import com.cco.feature.config.FeatureProperties;
import com.cco.feature.domain.model.FeatureAccumulator;
import com.cco.feature.domain.model.FeatureVector;
import com.cco.feature.domain.model.ValidatedReading;
import com.cco.feature.domain.port.ToleranceLookupPort;
import com.cco.feature.domain.service.FeatureComputation;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.KStream;
import org.apache.kafka.streams.kstream.Materialized;
import org.apache.kafka.streams.state.KeyValueStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeatureTopology {

    public static final String FEATURE_ACCUMULATOR_STORE = "feature-accumulators";

    @Bean
    public KStream<String, FeatureVector> featureStream(StreamsBuilder builder,
                                                        FeatureProperties properties,
                                                        ToleranceLookupPort toleranceLookupPort,
                                                        TelemetryKeyMapper keyMapper) {
        return build(builder, properties, toleranceLookupPort, keyMapper, new FeatureComputation());
    }

    public KStream<String, FeatureVector> build(StreamsBuilder builder,
                                                FeatureProperties properties,
                                                ToleranceLookupPort toleranceLookupPort,
                                                TelemetryKeyMapper keyMapper,
                                                FeatureComputation computation) {
        JsonSerde<ValidatedReading> readingSerde = new JsonSerde<>(ValidatedReading.class);
        JsonSerde<FeatureVector> vectorSerde = new JsonSerde<>(FeatureVector.class);
        FeatureAccumulatorSerde accumulatorSerde = new FeatureAccumulatorSerde();

        KStream<String, ValidatedReading> source = builder.stream(
                properties.getInputTopic(),
                org.apache.kafka.streams.kstream.Consumed.with(Serdes.String(), readingSerde)
        );

        KStream<String, FeatureVector> features = source
                .selectKey((ignored, reading) -> keyMapper.batchKey(reading))
                .groupByKey(org.apache.kafka.streams.kstream.Grouped.with(Serdes.String(), readingSerde))
                .aggregate(
                        () -> null,
                        (batchId, reading, previous) -> toleranceLookupPort
                                .findTolerance(reading.containerId(), reading.deviceTimestamp())
                                .map(tolerance -> computation.accumulate(previous, reading, tolerance))
                                .orElse(previous),
                        Materialized.<String, FeatureAccumulator, KeyValueStore<org.apache.kafka.common.utils.Bytes, byte[]>>as(FEATURE_ACCUMULATOR_STORE)
                                .withKeySerde(Serdes.String())
                                .withValueSerde(accumulatorSerde)
                )
                .toStream()
                .filter((batchId, accumulator) -> accumulator != null && accumulator.readingCount() > 0)
                .mapValues(FeatureAccumulator::toFeatureVector);

        features.to(properties.getOutputTopic(), org.apache.kafka.streams.kstream.Produced.with(Serdes.String(), vectorSerde));
        return features;
    }
}
