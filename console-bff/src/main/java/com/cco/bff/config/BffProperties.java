package com.cco.bff.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cco.bff")
public class BffProperties {

    private Kafka kafka = new Kafka();
    private Topics topics = new Topics();
    private Services services = new Services();

    public Kafka getKafka() {
        return kafka;
    }

    public void setKafka(Kafka kafka) {
        this.kafka = kafka;
    }

    public Topics getTopics() {
        return topics;
    }

    public void setTopics(Topics topics) {
        this.topics = topics;
    }

    public Services getServices() {
        return services;
    }

    public void setServices(Services services) {
        this.services = services;
    }

    public static class Kafka {
        private boolean enabled = true;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    public static class Topics {
        private String riskState = "reefer.risk.state";
        private String deviceAlerts = "device.alerts";

        public String getRiskState() {
            return riskState;
        }

        public void setRiskState(String riskState) {
            this.riskState = riskState;
        }

        public String getDeviceAlerts() {
            return deviceAlerts;
        }

        public void setDeviceAlerts(String deviceAlerts) {
            this.deviceAlerts = deviceAlerts;
        }
    }

    public static class Services {
        private String ontologyUrl = "http://localhost:8091";
        private String riskUrl = "http://localhost:8093";
        private String notificationUrl = "http://localhost:8094";
        private String auditUrl = "http://localhost:8095";
        private String agentUrl = "http://localhost:8096";
        private String rulUrl = "http://localhost:8000";
        private String knowledgeUrl = "http://localhost:8097";

        public String getOntologyUrl() {
            return ontologyUrl;
        }

        public void setOntologyUrl(String ontologyUrl) {
            this.ontologyUrl = ontologyUrl;
        }

        public String getRiskUrl() {
            return riskUrl;
        }

        public void setRiskUrl(String riskUrl) {
            this.riskUrl = riskUrl;
        }

        public String getNotificationUrl() {
            return notificationUrl;
        }

        public void setNotificationUrl(String notificationUrl) {
            this.notificationUrl = notificationUrl;
        }

        public String getAuditUrl() {
            return auditUrl;
        }

        public void setAuditUrl(String auditUrl) {
            this.auditUrl = auditUrl;
        }

        public String getAgentUrl() {
            return agentUrl;
        }

        public void setAgentUrl(String agentUrl) {
            this.agentUrl = agentUrl;
        }

        public String getRulUrl() {
            return rulUrl;
        }

        public void setRulUrl(String rulUrl) {
            this.rulUrl = rulUrl;
        }

        public String getKnowledgeUrl() {
            return knowledgeUrl;
        }

        public void setKnowledgeUrl(String knowledgeUrl) {
            this.knowledgeUrl = knowledgeUrl;
        }
    }
}
