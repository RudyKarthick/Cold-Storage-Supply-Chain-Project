package com.cco.ontology.domain.port;

import com.cco.ontology.domain.model.Carrier;

import java.util.Optional;

public interface CarrierStorePort {

    void save(Carrier carrier);

    Optional<Carrier> findById(String carrierId);
}
