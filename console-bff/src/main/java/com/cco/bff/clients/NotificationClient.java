package com.cco.bff.clients;

import com.cco.bff.api.dto.AlertView;
import com.cco.bff.api.dto.SnoozeRequest;

import java.util.List;

public interface NotificationClient {
    List<AlertView> openAlerts();

    AlertView acknowledge(String alertId);

    AlertView snooze(String alertId, SnoozeRequest request);
}
