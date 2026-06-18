package com.cco.agent.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DecisionLedgerRepository extends JpaRepository<DecisionLedgerEntity, String> {
}
