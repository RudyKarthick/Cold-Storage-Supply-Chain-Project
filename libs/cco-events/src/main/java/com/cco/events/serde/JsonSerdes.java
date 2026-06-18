package com.cco.events.serde;

import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;

public final class JsonSerdes {

    private JsonSerdes() {
    }

    public static <T> JsonSerializer<T> serializer() {
        return new JsonSerializer<>(CcoObjectMapper.create());
    }

    public static <T> JsonDeserializer<T> deserializer(Class<T> targetType) {
        JsonDeserializer<T> deserializer = new JsonDeserializer<>(targetType, CcoObjectMapper.create());
        deserializer.addTrustedPackages("com.cco.events");
        deserializer.setUseTypeHeaders(false);
        return deserializer;
    }
}
