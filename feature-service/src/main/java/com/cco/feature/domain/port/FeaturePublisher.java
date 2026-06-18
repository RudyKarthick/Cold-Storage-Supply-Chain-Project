package com.cco.feature.domain.port;

import com.cco.feature.domain.model.FeatureVector;

public interface FeaturePublisher {

    void publish(FeatureVector featureVector);
    // TODO FR-RUL-04, DR-LINEAGE-05: publish feature vectors to reefer.features with idempotent keys.
}
