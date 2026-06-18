package com.cco.notification.domain.port;

import com.cco.notification.domain.model.ColdChainAlert;
import com.cco.notification.domain.model.DeliveryReceipt;

import java.util.List;
import java.util.Optional;

public interface AlertStorePort {
    ColdChainAlert saveAlert(ColdChainAlert alert);

    Optional<ColdChainAlert> findAlert(String alertId);

    List<ColdChainAlert> findOpenAlerts();

    DeliveryReceipt saveReceipt(DeliveryReceipt receipt);
}
