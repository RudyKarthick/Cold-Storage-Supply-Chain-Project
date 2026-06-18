package com.cco.tms.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "cco")
public class TmsProperties {

    private final Kafka kafka = new Kafka();
    private final Tms tms = new Tms();

    public Kafka getKafka() {
        return kafka;
    }

    public Tms getTms() {
        return tms;
    }

    public static class Kafka {
        private Duration publishTimeout = Duration.ofSeconds(5);
        private final Topics topics = new Topics();

        public Duration getPublishTimeout() {
            return publishTimeout;
        }

        public void setPublishTimeout(Duration publishTimeout) {
            this.publishTimeout = publishTimeout;
        }

        public Topics getTopics() {
            return topics;
        }
    }

    public static class Topics {
        private String agentActionsProposed = "agent.actions.proposed";
        private String tmsActionsExecuted = "tms.actions.executed";
        private String tmsWebhooksInbound = "tms.webhooks.inbound";

        public String getAgentActionsProposed() {
            return agentActionsProposed;
        }

        public void setAgentActionsProposed(String agentActionsProposed) {
            this.agentActionsProposed = agentActionsProposed;
        }

        public String getTmsActionsExecuted() {
            return tmsActionsExecuted;
        }

        public void setTmsActionsExecuted(String tmsActionsExecuted) {
            this.tmsActionsExecuted = tmsActionsExecuted;
        }

        public String getTmsWebhooksInbound() {
            return tmsWebhooksInbound;
        }

        public void setTmsWebhooksInbound(String tmsWebhooksInbound) {
            this.tmsWebhooksInbound = tmsWebhooksInbound;
        }
    }

    public static class Tms {
        private String baseUrl = "http://localhost:9099";
        private String expediteToken = "local-expedite-token";
        private int retryAttempts = 2;
        private Duration retryWait = Duration.ofMillis(250);

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getExpediteToken() {
            return expediteToken;
        }

        public void setExpediteToken(String expediteToken) {
            this.expediteToken = expediteToken;
        }

        public int getRetryAttempts() {
            return retryAttempts;
        }

        public void setRetryAttempts(int retryAttempts) {
            this.retryAttempts = retryAttempts;
        }

        public Duration getRetryWait() {
            return retryWait;
        }

        public void setRetryWait(Duration retryWait) {
            this.retryWait = retryWait;
        }
    }
}
