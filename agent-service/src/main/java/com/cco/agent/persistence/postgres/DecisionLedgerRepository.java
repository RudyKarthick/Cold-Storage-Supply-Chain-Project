package com.cco.agent.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface DecisionLedgerRepository extends JpaRepository<DecisionLedgerEntity, String>,
        JpaSpecificationExecutor<DecisionLedgerEntity> {
}
