package com.cco.deviceregistry.persistence.postgres;

import com.cco.deviceregistry.domain.model.CalibrationRecord;
import com.cco.deviceregistry.domain.model.Device;
import com.cco.deviceregistry.domain.model.DeviceCertificate;
import com.cco.deviceregistry.domain.port.CalibrationStorePort;
import com.cco.deviceregistry.domain.port.DeviceStorePort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class PostgresDeviceStore implements DeviceStorePort, CalibrationStorePort {

    private final DeviceRepository deviceRepository;
    private final CalibrationRepository calibrationRepository;

    public PostgresDeviceStore(DeviceRepository deviceRepository,
                               CalibrationRepository calibrationRepository) {
        this.deviceRepository = deviceRepository;
        this.calibrationRepository = calibrationRepository;
    }

    @Override
    public Optional<Device> findByDeviceId(String deviceId) {
        // TODO DR-IDENT-01: map DeviceEntity to domain Device once query use cases are implemented.
        return deviceRepository.findById(deviceId)
                .map(entity -> new Device(
                        entity.getDeviceId(),
                        entity.getContainerId(),
                        entity.getCarrierId(),
                        entity.getRegisteredAt(),
                        entity.isActive(),
                        entity.getLatitude(),
                        entity.getLongitude()
                ));
    }

    @Override
    public void save(Device device) {
        // TODO DR-IDENT-01, SEC-IOT-01: persist canonical identity and certificate references.
        deviceRepository.save(new DeviceEntity(
                device.deviceId(),
                device.containerId(),
                device.carrierId(),
                device.registeredAt(),
                device.active(),
                device.latitude(),
                device.longitude()
        ));
    }

    @Override
    public void saveCertificate(DeviceCertificate certificate) {
        // TODO SEC-IOT-01: add certificate table/entity before implementing certificate persistence.
    }

    @Override
    public List<CalibrationRecord> findCalibrationByDeviceId(String deviceId) {
        // TODO DR-CAL-01, REG-AUD-01: map complete calibration history.
        return calibrationRepository.findByDeviceId(deviceId).stream()
                .map(entity -> new CalibrationRecord(
                        entity.getCalibrationId(),
                        entity.getDeviceId(),
                        entity.getCalibratedAt(),
                        entity.getSensorType(),
                        entity.getResult(),
                        entity.getTechnician()
                ))
                .toList();
    }

    @Override
    public void save(CalibrationRecord record) {
        // TODO DR-CAL-01, REG-AUD-01: persist calibration audit history.
        calibrationRepository.save(new CalibrationEntity(
                record.calibrationId(),
                record.deviceId(),
                record.calibratedAt(),
                record.sensorType(),
                record.result(),
                record.technician()
        ));
    }
}
