package com.cco.ontology.persistence.postgres;

import com.cco.ontology.domain.model.TemporalRelation;
import com.cco.ontology.domain.port.RelationStorePort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
public class PostgresRelationStore implements RelationStorePort {

    private final RelationRepository repository;

    public PostgresRelationStore(RelationRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(TemporalRelation relation) {
        repository.save(new RelationEntity(
                relation.fromId(),
                relation.toId(),
                relation.type().name(),
                relation.validFrom(),
                relation.validTo()
        ));
    }

    @Override
    public List<TemporalRelation> findActiveAt(String fromId,
                                                TemporalRelation.RelationType type,
                                                Instant asOf) {
        return repository.findActiveAt(fromId, type.name(), asOf)
                .stream()
                .map(e -> new TemporalRelation(
                        e.getFromId(), e.getToId(),
                        TemporalRelation.RelationType.valueOf(e.getRelationType()),
                        e.getValidFrom(), e.getValidTo()
                ))
                .toList();
    }

    @Override
    @Transactional
    public void closeRelation(String fromId, String toId,
                               TemporalRelation.RelationType type, Instant closedAt) {
        repository.closeActiveRelation(fromId, toId, type.name(), closedAt);
    }
}
