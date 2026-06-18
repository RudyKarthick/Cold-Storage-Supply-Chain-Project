package com.cco.notification.persistence.postgres;

import com.cco.notification.domain.model.AlertLifecycle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertRepository extends JpaRepository<AlertEntity, String> {
    List<AlertEntity> findByLifecycleOrderByCreatedAtDesc(AlertLifecycle lifecycle);
}
