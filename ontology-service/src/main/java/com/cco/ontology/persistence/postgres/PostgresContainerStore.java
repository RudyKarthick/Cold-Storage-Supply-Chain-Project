package com.cco.ontology.persistence.postgres;

import com.cco.ontology.domain.model.ReeferContainer;
import com.cco.ontology.domain.port.ContainerStorePort;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class PostgresContainerStore implements ContainerStorePort {

    private final ContainerRepository repository;

    public PostgresContainerStore(ContainerRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(ReeferContainer container) {
        repository.save(new ContainerEntity(container.containerId(), container.isoCode()));
    }

    @Override
    public Optional<ReeferContainer> findById(String containerId) {
        return repository.findById(containerId)
                .map(e -> new ReeferContainer(e.getContainerId(), e.getIsoCode()));
    }
}
