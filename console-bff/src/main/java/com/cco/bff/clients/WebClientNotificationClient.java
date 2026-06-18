package com.cco.bff.clients;

import com.cco.bff.api.dto.AlertView;
import com.cco.bff.api.dto.SnoozeRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;

@Component
public class WebClientNotificationClient implements NotificationClient {

    private final WebClient notificationWebClient;

    public WebClientNotificationClient(@Qualifier("notificationWebClient") WebClient notificationWebClient) {
        this.notificationWebClient = notificationWebClient;
    }

    @Override
    public List<AlertView> openAlerts() {
        return notificationWebClient.get()
                .uri("/alerts/open")
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<List<AlertView>>() {})
                .blockOptional()
                .orElse(List.of());
    }

    @Override
    public AlertView acknowledge(String alertId) {
        return notificationWebClient.post()
                .uri("/alerts/{alertId}/ack", alertId)
                .retrieve()
                .bodyToMono(AlertView.class)
                .block();
    }

    @Override
    public AlertView snooze(String alertId, SnoozeRequest request) {
        return notificationWebClient.post()
                .uri("/alerts/{alertId}/snooze", alertId)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(AlertView.class)
                .block();
    }
}
