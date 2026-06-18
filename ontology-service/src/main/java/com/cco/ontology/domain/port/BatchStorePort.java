package com.cco.ontology.domain.port;

import com.cco.ontology.domain.model.PerishableBatch;

import java.util.Optional;

public interface BatchStorePort {

    void save(PerishableBatch batch);

    Optional<PerishableBatch> findById(String batchId);
}
