package com.cco.notification.persistence.postgres;

import com.cco.notification.domain.model.AlertLifecycle;
import com.cco.notification.domain.model.ColdChainAlert;
import com.cco.notification.domain.model.DeliveryReceipt;
import com.cco.notification.domain.port.AlertStorePort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class PostgresAlertStore implements AlertStorePort {

    private final AlertRepository alertRepository;
    private final DeliveryReceiptRepository receiptRepository;

    public PostgresAlertStore(AlertRepository alertRepository,
                              DeliveryReceiptRepository receiptRepository) {
        this.alertRepository = alertRepository;
        this.receiptRepository = receiptRepository;
    }

    @Override
    public ColdChainAlert saveAlert(ColdChainAlert alert) {
        return toDomain(alertRepository.save(toEntity(alert)));
    }

    @Override
    public Optional<ColdChainAlert> findAlert(String alertId) {
        return alertRepository.findById(alertId).map(this::toDomain);
    }

    @Override
    public List<ColdChainAlert> findOpenAlerts() {
        return alertRepository.findByLifecycleOrderByCreatedAtDesc(AlertLifecycle.OPEN)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public DeliveryReceipt saveReceipt(DeliveryReceipt receipt) {
        DeliveryReceiptEntity entity = receiptRepository.save(new DeliveryReceiptEntity(
                receipt.receiptId(),
                receipt.notificationId(),
                receipt.channel(),
                receipt.delivered(),
                receipt.deliveredAt(),
                receipt.message()
        ));
        return new DeliveryReceipt(
                entity.getReceiptId(),
                entity.getNotificationId(),
                entity.getChannel(),
                entity.isDelivered(),
                entity.getDeliveredAt(),
                entity.getMessage()
        );
    }

    private AlertEntity toEntity(ColdChainAlert alert) {
        return new AlertEntity(
                alert.alertId(),
                alert.sourceEventId(),
                alert.containerId(),
                alert.severity(),
                alert.lifecycle(),
                alert.reason(),
                alert.createdAt(),
                alert.acknowledgedAt(),
                alert.snoozedUntil(),
                alert.snoozeReason()
        );
    }

    private ColdChainAlert toDomain(AlertEntity entity) {
        return new ColdChainAlert(
                entity.getAlertId(),
                entity.getSourceEventId(),
                entity.getContainerId(),
                entity.getSeverity(),
                entity.getLifecycle(),
                entity.getReason(),
                entity.getCreatedAt(),
                entity.getAcknowledgedAt(),
                entity.getSnoozedUntil(),
                entity.getSnoozeReason()
        );
    }
}
