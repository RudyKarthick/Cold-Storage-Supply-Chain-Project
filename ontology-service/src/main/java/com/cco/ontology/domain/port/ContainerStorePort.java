package com.cco.ontology.domain.port;

import com.cco.ontology.domain.model.ReeferContainer;

import java.util.Optional;

public interface ContainerStorePort {

    void save(ReeferContainer container);

    Optional<ReeferContainer> findById(String containerId);
}
