package com.cco.deviceregistry.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceRepository extends JpaRepository<DeviceEntity, String> {
    // TODO DR-IDENT-01: add source-of-truth identity query methods.
}
