package com.cco.deviceregistry.domain.port;

import com.cco.deviceregistry.domain.model.Device;
import com.cco.deviceregistry.domain.model.DeviceCertificate;

import java.util.Optional;

public interface DeviceStorePort {

    Optional<Device> findByDeviceId(String deviceId);

    void save(Device device);

    void saveCertificate(DeviceCertificate certificate);

    // TODO DR-IDENT-01, SEC-IOT-01: expose identity/certificate queries required by DeviceRegistryService.
}
