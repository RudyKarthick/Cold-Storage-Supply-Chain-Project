package com.cco.notification.persistence.postgres;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeliveryReceiptRepository extends JpaRepository<DeliveryReceiptEntity, String> {
    List<DeliveryReceiptEntity> findByNotificationIdOrderByDeliveredAtDesc(String notificationId);
}
