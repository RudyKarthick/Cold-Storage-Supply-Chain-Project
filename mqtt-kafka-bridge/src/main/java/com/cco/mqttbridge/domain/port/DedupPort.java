package com.cco.mqttbridge.domain.port;

import com.cco.mqttbridge.domain.model.RawMqttMessage;

public interface DedupPort {

    boolean markIfNew(RawMqttMessage message);
}
