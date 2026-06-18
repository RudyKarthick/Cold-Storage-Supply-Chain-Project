package com.cco.tms.tmsclient;

import com.cco.tms.config.TmsProperties;
import com.cco.tms.domain.model.ProposedAction;
import com.cco.tms.domain.model.TmsExecutionResult;
import com.cco.tms.domain.port.TmsClientPort;
import io.github.resilience4j.retry.RetryRegistry;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

@Component
public class HttpTmsClient implements TmsClientPort {

    private final RestTemplate restTemplate = new RestTemplate();
    private final TmsProperties properties;
    private final RetryRegistry retryRegistry;

    public HttpTmsClient(TmsProperties properties, RetryRegistry retryRegistry) {
        this.properties = properties;
        this.retryRegistry = retryRegistry;
    }

    @Override
    public TmsExecutionResult expedite(ProposedAction action) {
        return executeWithRetry(() -> post(
                "/api/v1/shipments/" + action.containerId() + "/priority",
                Map.of("priority", action.requestedPriority(), "actionId", action.actionId())
        ));
    }

    @Override
    public TmsExecutionResult rollbackExpedite(ProposedAction action) {
        return executeWithRetry(() -> post(
                "/api/v1/shipments/" + action.containerId() + "/priority/rollback",
                Map.of("actionId", action.actionId())
        ));
    }

    private TmsExecutionResult executeWithRetry(Supplier<TmsExecutionResult> supplier) {
        return io.github.resilience4j.retry.Retry.decorateSupplier(
                retryRegistry.retry("carrier-tms"),
                supplier
        ).get();
    }

    @SuppressWarnings("unchecked")
    private TmsExecutionResult post(String path, Map<String, Object> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(properties.getTms().getExpediteToken());
        Map<String, Object> response = restTemplate.postForObject(
                properties.getTms().getBaseUrl() + path,
                new HttpEntity<>(body, headers),
                Map.class
        );
        Map<String, Object> details = response == null ? Map.of() : new LinkedHashMap<>(response);
        String reference = response == null ? null : stringValue(response.get("reference"));
        return TmsExecutionResult.accepted(reference, details);
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
