package com.cco.tms.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ActionLedgerRepository extends JpaRepository<ActionLedgerEntity, String> {
}
