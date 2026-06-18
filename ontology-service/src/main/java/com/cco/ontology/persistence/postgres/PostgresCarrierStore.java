package com.cco.ontology.persistence.postgres;

import com.cco.ontology.domain.model.Carrier;
import com.cco.ontology.domain.port.CarrierStorePort;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class PostgresCarrierStore implements CarrierStorePort {

    private final CarrierRepository repository;

    public PostgresCarrierStore(CarrierRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(Carrier carrier) {
        repository.save(new CarrierEntity(carrier.carrierId(), carrier.name(), carrier.scacCode()));
    }

    @Override
    public Optional<Carrier> findById(String carrierId) {
        return repository.findById(carrierId)
                .map(e -> new Carrier(e.getCarrierId(), e.getName(), e.getScacCode()));
    }
}
