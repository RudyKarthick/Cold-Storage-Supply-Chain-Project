package com.cco.agent.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "cco.agent")
public class AgentProperties {

    private boolean enabled;
    private String knowledgeServiceUrl = "http://localhost:8085";
    private String llmModel = "llama3.1";
    private double confidenceThreshold = 0.80;
    private int proposalsPerContainerWindow = 1;
    private Duration rateLimitWindow = Duration.ofMinutes(10);
    private int loopHistorySize = 3;
    private int defaultCurrentPriority = 5;
    private int expediteRequestedPriority = 1;
    private Duration externalCallTimeout = Duration.ofSeconds(5);
    private Duration kafkaSendTimeout = Duration.ofSeconds(5);
    private List<String> allowedActions = new ArrayList<>(List.of("EXPEDITE", "ROLLBACK_EXPEDITE"));
    private Topics topics = new Topics();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getKnowledgeServiceUrl() {
        return knowledgeServiceUrl;
    }

    public void setKnowledgeServiceUrl(String knowledgeServiceUrl) {
        this.knowledgeServiceUrl = knowledgeServiceUrl;
    }

    public String getLlmModel() {
        return llmModel;
    }

    public void setLlmModel(String llmModel) {
        this.llmModel = llmModel;
    }

    public double getConfidenceThreshold() {
        return confidenceThreshold;
    }

    public void setConfidenceThreshold(double confidenceThreshold) {
        this.confidenceThreshold = confidenceThreshold;
    }

    public int getProposalsPerContainerWindow() {
        return proposalsPerContainerWindow;
    }

    public void setProposalsPerContainerWindow(int proposalsPerContainerWindow) {
        this.proposalsPerContainerWindow = proposalsPerContainerWindow;
    }

    public Duration getRateLimitWindow() {
        return rateLimitWindow;
    }

    public void setRateLimitWindow(Duration rateLimitWindow) {
        this.rateLimitWindow = rateLimitWindow;
    }

    public int getLoopHistorySize() {
        return loopHistorySize;
    }

    public void setLoopHistorySize(int loopHistorySize) {
        this.loopHistorySize = loopHistorySize;
    }

    public int getDefaultCurrentPriority() {
        return defaultCurrentPriority;
    }

    public void setDefaultCurrentPriority(int defaultCurrentPriority) {
        this.defaultCurrentPriority = defaultCurrentPriority;
    }

    public int getExpediteRequestedPriority() {
        return expediteRequestedPriority;
    }

    public void setExpediteRequestedPriority(int expediteRequestedPriority) {
        this.expediteRequestedPriority = expediteRequestedPriority;
    }

    public Duration getExternalCallTimeout() {
        return externalCallTimeout;
    }

    public void setExternalCallTimeout(Duration externalCallTimeout) {
        this.externalCallTimeout = externalCallTimeout;
    }

    public Duration getKafkaSendTimeout() {
        return kafkaSendTimeout;
    }

    public void setKafkaSendTimeout(Duration kafkaSendTimeout) {
        this.kafkaSendTimeout = kafkaSendTimeout;
    }

    public List<String> getAllowedActions() {
        return allowedActions;
    }

    public void setAllowedActions(List<String> allowedActions) {
        this.allowedActions = allowedActions;
    }

    public Topics getTopics() {
        return topics;
    }

    public void setTopics(Topics topics) {
        this.topics = topics;
    }

    public static class Topics {
        private String riskState = "reefer.risk.state";
        private String actionProposed = "agent.actions.proposed";
        private String decisionLog = "agent.decisions.log";

        public String getRiskState() {
            return riskState;
        }

        public void setRiskState(String riskState) {
            this.riskState = riskState;
        }

        public String getActionProposed() {
            return actionProposed;
        }

        public void setActionProposed(String actionProposed) {
            this.actionProposed = actionProposed;
        }

        public String getDecisionLog() {
            return decisionLog;
        }

        public void setDecisionLog(String decisionLog) {
            this.decisionLog = decisionLog;
        }
    }
}
