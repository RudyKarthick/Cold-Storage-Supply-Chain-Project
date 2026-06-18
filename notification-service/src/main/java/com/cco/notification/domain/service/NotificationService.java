package com.cco.notification.domain.service;

import com.cco.events.device.DeviceAlert;
import com.cco.events.risk.RiskStateTransition;
import com.cco.notification.config.NotificationProperties;
import com.cco.notification.domain.model.CarrierNotification;
import com.cco.notification.domain.model.ColdChainAlert;
import com.cco.notification.domain.model.DeliveryReceipt;
import com.cco.notification.domain.model.NotificationChannel;
import com.cco.notification.domain.model.NotificationDecision;
import com.cco.notification.domain.port.AlertStorePort;
import com.cco.notification.domain.port.DeliveryChannelPort;
import com.cco.notification.domain.port.NotificationIdempotencyPort;
import com.cco.notification.domain.port.NotificationPublisher;
import com.cco.notification.messaging.in.TmsActionExecuted;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    private static final Duration DEFAULT_SNOOZE_DURATION = Duration.ofMinutes(30);

    private final NotificationRouter router;
    private final AlertLifecycleService lifecycleService;
    private final AlertStorePort alertStore;
    private final NotificationIdempotencyPort idempotencyPort;
    private final NotificationPublisher publisher;
    private final NotificationProperties properties;
    private final Map<NotificationChannel, DeliveryChannelPort> deliveryChannels;

    public NotificationService(NotificationRouter router,
                               AlertLifecycleService lifecycleService,
                               AlertStorePort alertStore,
                               NotificationIdempotencyPort idempotencyPort,
                               NotificationPublisher publisher,
                               NotificationProperties properties,
                               List<DeliveryChannelPort> deliveryChannels) {
        this.router = router;
        this.lifecycleService = lifecycleService;
        this.alertStore = alertStore;
        this.idempotencyPort = idempotencyPort;
        this.publisher = publisher;
        this.properties = properties;
        this.deliveryChannels = deliveryChannels.stream()
                .collect(Collectors.toMap(DeliveryChannelPort::channel, Function.identity()));
    }

    @Transactional
    public NotificationDecision processRiskTransition(RiskStateTransition transition) {
        boolean duplicate = idempotencyPort.seen(transition.transitionId());
        NotificationDecision decision = router.routeRiskTransition(transition, duplicate);
        if (!duplicate) {
            persistDeliverPublish(decision);
            idempotencyPort.markSeen(transition.transitionId());
        }
        return decision;
    }

    @Transactional
    public NotificationDecision processDeviceAlert(DeviceAlert alert) {
        String eventId = alert.alertId();
        boolean duplicate = eventId != null && idempotencyPort.seen(eventId);
        NotificationDecision decision = router.routeDeviceAlert(alert, duplicate);
        if (!duplicate) {
            persistDeliverPublish(decision);
            if (eventId != null) {
                idempotencyPort.markSeen(eventId);
            }
        }
        return decision;
    }

    @Transactional
    public NotificationDecision processTmsAction(TmsActionExecuted action) {
        boolean duplicate = action.actionId() != null && idempotencyPort.seen(action.actionId());
        NotificationDecision decision = router.routeTmsAction(action, duplicate);
        if (!duplicate) {
            persistDeliverPublish(decision);
            if (action.actionId() != null) {
                idempotencyPort.markSeen(action.actionId());
            }
        }
        return decision;
    }

    public List<ColdChainAlert> findOpenAlerts() {
        return alertStore.findOpenAlerts();
    }

    @Transactional
    public Optional<ColdChainAlert> acknowledge(String alertId) {
        return alertStore.findAlert(alertId)
                .map(alert -> alertStore.saveAlert(lifecycleService.acknowledge(alert, Instant.now())));
    }

    @Transactional
    public Optional<ColdChainAlert> snooze(String alertId, String reason) {
        return alertStore.findAlert(alertId)
                .map(alert -> alertStore.saveAlert(
                        lifecycleService.snooze(alert, reason, DEFAULT_SNOOZE_DURATION, Instant.now())));
    }

    private void persistDeliverPublish(NotificationDecision decision) {
        for (ColdChainAlert alert : decision.coldChainAlerts()) {
            alertStore.saveAlert(alert);
            DeliveryReceipt receipt = deliverColdChainAlert(alert);
            alertStore.saveReceipt(receipt);
            publisher.publishColdChainAlert(alert);
        }
        for (CarrierNotification notification : decision.carrierNotifications()) {
            DeliveryReceipt receipt = deliverCarrierNotification(notification);
            alertStore.saveReceipt(receipt);
            publisher.publishCarrierNotification(notification);
        }
    }

    private DeliveryReceipt deliverColdChainAlert(ColdChainAlert alert) {
        return deliverWithRetry(alert.alertId(), properties.getDispatchChannel(),
                channel -> channel.sendColdChainAlert(alert));
    }

    private DeliveryReceipt deliverCarrierNotification(CarrierNotification notification) {
        return deliverWithRetry(notification.notificationId(), properties.getCarrierChannel(),
                channel -> channel.sendCarrierNotification(notification));
    }

    private DeliveryReceipt deliverWithRetry(String notificationId,
                                             NotificationChannel channel,
                                             Function<DeliveryChannelPort, DeliveryReceipt> sender) {
        DeliveryChannelPort deliveryChannel = deliveryChannels.get(channel);
        if (deliveryChannel == null) {
            throw new IllegalStateException("No delivery channel configured for " + channel);
        }
        DeliveryReceipt lastReceipt = null;
        int attempts = Math.max(1, properties.getDeliveryRetryAttempts());
        for (int attempt = 0; attempt < attempts; attempt++) {
            lastReceipt = sender.apply(deliveryChannel);
            if (lastReceipt.delivered()) {
                return lastReceipt;
            }
            sleepBackoff();
        }
        return lastReceipt == null
                ? DeliveryReceipt.failed(notificationId, channel, "Delivery was not attempted")
                : lastReceipt;
    }

    private void sleepBackoff() {
        try {
            Thread.sleep(properties.getDeliveryRetryBackoff().toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while retrying notification delivery", e);
        }
    }
}
