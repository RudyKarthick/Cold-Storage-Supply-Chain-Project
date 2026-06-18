package com.cco.notification.domain.port;

import com.cco.notification.domain.model.CarrierNotification;
import com.cco.notification.domain.model.ColdChainAlert;
import com.cco.notification.domain.model.DeliveryReceipt;
import com.cco.notification.domain.model.NotificationChannel;

public interface DeliveryChannelPort {
    NotificationChannel channel();

    DeliveryReceipt sendColdChainAlert(ColdChainAlert alert);

    DeliveryReceipt sendCarrierNotification(CarrierNotification notification);
}
