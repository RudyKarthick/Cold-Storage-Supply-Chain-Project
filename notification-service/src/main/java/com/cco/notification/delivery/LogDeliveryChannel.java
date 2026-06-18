package com.cco.notification.delivery;

import com.cco.notification.domain.model.CarrierNotification;
import com.cco.notification.domain.model.ColdChainAlert;
import com.cco.notification.domain.model.DeliveryReceipt;
import com.cco.notification.domain.model.NotificationChannel;
import com.cco.notification.domain.port.DeliveryChannelPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LogDeliveryChannel implements DeliveryChannelPort {

    private static final Logger log = LoggerFactory.getLogger(LogDeliveryChannel.class);

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.LOG;
    }

    @Override
    public DeliveryReceipt sendColdChainAlert(ColdChainAlert alert) {
        log.info("Dispatch cold-chain alert {} for container {}", alert.alertId(), alert.containerId());
        return DeliveryReceipt.delivered(alert.alertId(), channel(), "Logged cold-chain alert");
    }

    @Override
    public DeliveryReceipt sendCarrierNotification(CarrierNotification notification) {
        log.info("Carrier notification {} for container {}", notification.notificationId(), notification.containerId());
        return DeliveryReceipt.delivered(notification.notificationId(), channel(), "Logged carrier notification");
    }
}
