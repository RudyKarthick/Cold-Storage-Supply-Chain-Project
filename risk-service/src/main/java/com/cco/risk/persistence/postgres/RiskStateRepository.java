package com.cco.risk.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RiskStateRepository extends JpaRepository<RiskStateEntity, String> {
}
