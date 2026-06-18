package com.cco.knowledge.support;

import com.cco.knowledge.config.KnowledgeProperties;
import com.cco.knowledge.domain.port.EmbeddingPort;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class FakeEmbeddingModel implements EmbeddingPort {

    private final KnowledgeProperties properties;

    public FakeEmbeddingModel(KnowledgeProperties properties) {
        this.properties = properties;
    }

    @Override
    public double[] embed(String text) {
        double[] vector = new double[properties.getEmbeddingDimension()];
        String lower = text.toLowerCase();
        if (lower.contains("salmon")) {
            vector[0] = 1.0;
        }
        if (lower.contains("dscsa") || lower.contains("record")) {
            vector[1] = 1.0;
        }
        if (lower.contains("runbook") || lower.contains("outage")) {
            vector[2] = 1.0;
        }
        if (lower.contains("expedite")) {
            vector[3] = 0.5;
        }
        if (isZero(vector)) {
            vector[properties.getEmbeddingDimension() - 1] = 1.0;
        }
        return vector;
    }

    private boolean isZero(double[] vector) {
        for (double value : vector) {
            if (value != 0.0) {
                return false;
            }
        }
        return true;
    }
}
