package com.cco.feature.integration.ontology;

import com.cco.feature.config.FeatureProperties;
import com.cco.feature.domain.model.ThermalTolerance;
import com.cco.feature.domain.port.ToleranceLookupPort;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Component
public class OntologyToleranceAdapter implements ToleranceLookupPort {

    private final FeatureProperties properties;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OntologyToleranceAdapter(FeatureProperties properties) {
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Override
    public Optional<ThermalTolerance> findTolerance(String containerId, Instant asOf) {
        try {
            String body = objectMapper.writeValueAsString(new GraphQuery(containerId, asOf));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(properties.getOntologyBaseUrl() + "/containers/graph-query"))
                    .timeout(Duration.ofSeconds(3))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 404) {
                return Optional.empty();
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Ontology tolerance lookup failed with HTTP " + response.statusCode());
            }

            JsonNode profile = objectMapper.readTree(response.body()).path("batch").path("thermalProfile");
            if (profile.isMissingNode() || profile.isNull()) {
                return Optional.empty();
            }
            return Optional.of(new ThermalTolerance(
                    profile.path("minTempCelsius").asDouble(),
                    profile.path("maxTempCelsius").asDouble(),
                    profile.path("idealTempCelsius").asDouble()
            ));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted during ontology tolerance lookup", e);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to resolve thermal tolerance for container " + containerId, e);
        }
    }

    private record GraphQuery(String containerId, Instant asOf) {
    }
}
