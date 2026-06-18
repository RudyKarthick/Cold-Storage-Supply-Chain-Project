package com.cco.notification.domain.port;

import com.cco.notification.domain.model.CarrierNotification;
import com.cco.notification.domain.model.ColdChainAlert;

public interface NotificationPublisher {
    void publishColdChainAlert(ColdChainAlert alert);

    void publishCarrierNotification(CarrierNotification notification);
}
