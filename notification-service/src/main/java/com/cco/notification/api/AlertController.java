package com.cco.notification.api;

import com.cco.notification.api.dto.AlertView;
import com.cco.notification.api.dto.SnoozeRequest;
import com.cco.notification.domain.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/alerts")
public class AlertController {

    private final NotificationService notificationService;

    public AlertController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/open")
    public List<AlertView> openAlerts() {
        return notificationService.findOpenAlerts().stream()
                .map(AlertView::from)
                .toList();
    }

    @PostMapping("/{alertId}/ack")
    public ResponseEntity<AlertView> acknowledge(@PathVariable String alertId) {
        return notificationService.acknowledge(alertId)
                .map(AlertView::from)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/{alertId}/snooze")
    public ResponseEntity<AlertView> snooze(@PathVariable String alertId,
                                            @Valid @RequestBody SnoozeRequest request) {
        return notificationService.snooze(alertId, request.reason())
                .map(AlertView::from)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
