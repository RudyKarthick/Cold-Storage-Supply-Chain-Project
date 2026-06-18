package com.cco.deviceregistry.api;

import com.cco.deviceregistry.api.dto.DeviceView;
import com.cco.deviceregistry.api.dto.RegisterDeviceRequest;
import com.cco.deviceregistry.domain.model.Device;
import com.cco.deviceregistry.domain.service.DeviceRegistryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/devices", "/api/devices"})
public class DeviceController {

    private final DeviceRegistryService deviceRegistryService;

    public DeviceController(DeviceRegistryService deviceRegistryService) {
        this.deviceRegistryService = deviceRegistryService;
    }

    @GetMapping("/{deviceId}")
    public ResponseEntity<DeviceView> getDevice(@PathVariable String deviceId) {
        // TODO FR-ING-08, FR-UI-06, SEC-AUD-01: return identity, certificate metadata,
        // calibration history, and canonical shadow through the domain service.
        return deviceRegistryService.findDeviceView(deviceId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<DeviceView> registerDevice(@RequestBody RegisterDeviceRequest request) {
        DeviceView view = deviceRegistryService.registerDevice(new Device(
                request.deviceId(),
                request.containerId(),
                request.carrierId(),
                null,
                true,
                request.latitude(),
                request.longitude()
        ));
        return ResponseEntity.ok(view);
    }
}
