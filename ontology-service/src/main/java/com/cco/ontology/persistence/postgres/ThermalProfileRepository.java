package com.cco.ontology.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ThermalProfileRepository extends JpaRepository<ThermalProfileEntity, String> {}
