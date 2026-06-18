package com.cco.deviceregistry.domain.port;

import com.cco.deviceregistry.domain.model.DeviceShadow;

import java.util.List;
import java.util.Optional;

public interface DeviceShadowPort {

    Optional<DeviceShadow> findByDeviceId(String deviceId);

    List<DeviceShadow> findAll();

    void save(DeviceShadow shadow);

    // TODO FR-ING-08, FR-UI-06: implement canonical shadow storage with configured TTL.
}
