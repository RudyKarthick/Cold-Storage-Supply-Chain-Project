package com.cco.knowledge.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ChunkRepository extends JpaRepository<ChunkEntity, String> {
    long countBySourceId(String sourceId);
}
