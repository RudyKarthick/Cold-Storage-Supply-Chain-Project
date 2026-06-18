package com.cco.feature.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "cco.feature")
public class FeatureProperties {

    private String inputTopic = "reefer.telemetry.validated";
    private String outputTopic = "reefer.features";
    private Duration aggregationWindow = Duration.ofMinutes(15);
    private Duration gracePeriod = Duration.ofMinutes(2);
    private double defaultExcursionThresholdCelsius = 0.0;
    private String ontologyBaseUrl = "http://localhost:8080";

    public String getInputTopic() { return inputTopic; }
    public void setInputTopic(String inputTopic) { this.inputTopic = inputTopic; }

    public String getOutputTopic() { return outputTopic; }
    public void setOutputTopic(String outputTopic) { this.outputTopic = outputTopic; }

    public Duration getAggregationWindow() { return aggregationWindow; }
    public void setAggregationWindow(Duration aggregationWindow) { this.aggregationWindow = aggregationWindow; }

    public Duration getGracePeriod() { return gracePeriod; }
    public void setGracePeriod(Duration gracePeriod) { this.gracePeriod = gracePeriod; }

    public double getDefaultExcursionThresholdCelsius() { return defaultExcursionThresholdCelsius; }
    public void setDefaultExcursionThresholdCelsius(double defaultExcursionThresholdCelsius) {
        this.defaultExcursionThresholdCelsius = defaultExcursionThresholdCelsius;
    }

    public String getOntologyBaseUrl() { return ontologyBaseUrl; }
    public void setOntologyBaseUrl(String ontologyBaseUrl) { this.ontologyBaseUrl = ontologyBaseUrl; }
}
