package com.cco.audit.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cco.audit")
public class AuditProperties {

    private String genesisHash = "0000000000000000000000000000000000000000000000000000000000000000";
    private Topics topics = new Topics();

    public String getGenesisHash() {
        return genesisHash;
    }

    public void setGenesisHash(String genesisHash) {
        this.genesisHash = genesisHash;
    }

    public Topics getTopics() {
        return topics;
    }

    public void setTopics(Topics topics) {
        this.topics = topics;
    }

    public static class Topics {
        private String decisionLog = "agent.decisions.log";
        private String tmsActionsExecuted = "tms.actions.executed";
        private String riskState = "reefer.risk.state";
        private String notificationsOutbound = "notifications.outbound";

        public String getDecisionLog() {
            return decisionLog;
        }

        public void setDecisionLog(String decisionLog) {
            this.decisionLog = decisionLog;
        }

        public String getTmsActionsExecuted() {
            return tmsActionsExecuted;
        }

        public void setTmsActionsExecuted(String tmsActionsExecuted) {
            this.tmsActionsExecuted = tmsActionsExecuted;
        }

        public String getRiskState() {
            return riskState;
        }

        public void setRiskState(String riskState) {
            this.riskState = riskState;
        }

        public String getNotificationsOutbound() {
            return notificationsOutbound;
        }

        public void setNotificationsOutbound(String notificationsOutbound) {
            this.notificationsOutbound = notificationsOutbound;
        }
    }
}
