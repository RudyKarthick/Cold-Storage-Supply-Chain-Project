package com.cco.deviceregistry.domain.port;

import com.cco.deviceregistry.domain.model.DeviceAlert;

public interface DeviceAlertPublisher {

    void publish(DeviceAlert alert);

    // TODO EC-SEN-01, EC-SEN-07, EC-SEN-02: publish alerts to device.alerts.
}
