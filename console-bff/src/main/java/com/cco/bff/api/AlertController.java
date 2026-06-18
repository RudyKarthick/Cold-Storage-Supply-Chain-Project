package com.cco.bff.api;

import com.cco.bff.api.dto.AlertView;
import com.cco.bff.api.dto.SnoozeRequest;
import com.cco.bff.clients.NotificationClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bff/alerts")
public class AlertController {

    private final NotificationClient notificationClient;

    public AlertController(NotificationClient notificationClient) {
        this.notificationClient = notificationClient;
    }

    @GetMapping("/open")
    public List<AlertView> open() {
        return notificationClient.openAlerts();
    }

    @PostMapping("/{alertId}/ack")
    public AlertView acknowledge(@PathVariable String alertId) {
        return notificationClient.acknowledge(alertId);
    }

    @PostMapping("/{alertId}/snooze")
    public AlertView snooze(@PathVariable String alertId, @RequestBody SnoozeRequest request) {
        return notificationClient.snooze(alertId, request);
    }
}
