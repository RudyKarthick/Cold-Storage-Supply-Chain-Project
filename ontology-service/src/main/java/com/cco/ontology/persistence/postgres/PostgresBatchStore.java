package com.cco.ontology.persistence.postgres;

import com.cco.ontology.domain.model.CommodityClass;
import com.cco.ontology.domain.model.PerishableBatch;
import com.cco.ontology.domain.port.BatchStorePort;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class PostgresBatchStore implements BatchStorePort {

    private final BatchRepository repository;

    public PostgresBatchStore(BatchRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(PerishableBatch batch) {
        repository.save(new BatchEntity(
                batch.batchId(),
                batch.commodityClass().name(),
                batch.lotId(),
                batch.customsDeclarationId()
        ));
    }

    @Override
    public Optional<PerishableBatch> findById(String batchId) {
        return repository.findById(batchId)
                .map(e -> new PerishableBatch(
                        e.getBatchId(),
                        CommodityClass.valueOf(e.getCommodityClass()),
                        e.getLotId(),
                        e.getCustomsDeclarationId()
                ));
    }
}
