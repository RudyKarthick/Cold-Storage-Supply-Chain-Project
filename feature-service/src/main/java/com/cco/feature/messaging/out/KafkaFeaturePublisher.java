package com.cco.feature.messaging.out;

import com.cco.feature.domain.model.FeatureVector;
import com.cco.feature.domain.port.FeaturePublisher;
import org.springframework.stereotype.Component;

@Component
public class KafkaFeaturePublisher implements FeaturePublisher {

    @Override
    public void publish(FeatureVector featureVector) {
        // TODO FR-RUL-04, DR-LINEAGE-05: publish FeatureVector to reefer.features when not emitted directly by topology.
    }
}
