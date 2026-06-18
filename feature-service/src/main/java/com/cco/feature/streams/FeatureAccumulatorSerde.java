package com.cco.feature.streams;

import com.cco.feature.domain.model.FeatureAccumulator;
import org.apache.kafka.common.serialization.Serde;

public class FeatureAccumulatorSerde implements Serde<FeatureAccumulator> {

    private final JsonSerde<FeatureAccumulator> delegate = new JsonSerde<>(FeatureAccumulator.class);

    @Override
    public org.apache.kafka.common.serialization.Serializer<FeatureAccumulator> serializer() {
        return delegate.serializer();
    }

    @Override
    public org.apache.kafka.common.serialization.Deserializer<FeatureAccumulator> deserializer() {
        return delegate.deserializer();
    }
}
