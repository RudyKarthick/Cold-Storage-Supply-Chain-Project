package com.cco.notification.config;

import com.cco.notification.domain.model.NotificationChannel;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "cco.notification")
public class NotificationProperties {

    private long idempotencyTtlDays = 7;
    private int deliveryRetryAttempts = 2;
    private Duration deliveryRetryBackoff = Duration.ofMillis(250);
    private NotificationChannel dispatchChannel = NotificationChannel.LOG;
    private NotificationChannel carrierChannel = NotificationChannel.LOG;
    private String emailFrom = "noreply@coldchain.local";
    private String dispatchEmailTo = "dispatch@coldchain.local";
    private String carrierEmailTo = "carrier@coldchain.local";

    public long getIdempotencyTtlDays() {
        return idempotencyTtlDays;
    }

    public void setIdempotencyTtlDays(long idempotencyTtlDays) {
        this.idempotencyTtlDays = idempotencyTtlDays;
    }

    public int getDeliveryRetryAttempts() {
        return deliveryRetryAttempts;
    }

    public void setDeliveryRetryAttempts(int deliveryRetryAttempts) {
        this.deliveryRetryAttempts = deliveryRetryAttempts;
    }

    public Duration getDeliveryRetryBackoff() {
        return deliveryRetryBackoff;
    }

    public void setDeliveryRetryBackoff(Duration deliveryRetryBackoff) {
        this.deliveryRetryBackoff = deliveryRetryBackoff;
    }

    public NotificationChannel getDispatchChannel() {
        return dispatchChannel;
    }

    public void setDispatchChannel(NotificationChannel dispatchChannel) {
        this.dispatchChannel = dispatchChannel;
    }

    public NotificationChannel getCarrierChannel() {
        return carrierChannel;
    }

    public void setCarrierChannel(NotificationChannel carrierChannel) {
        this.carrierChannel = carrierChannel;
    }

    public String getEmailFrom() {
        return emailFrom;
    }

    public void setEmailFrom(String emailFrom) {
        this.emailFrom = emailFrom;
    }

    public String getDispatchEmailTo() {
        return dispatchEmailTo;
    }

    public void setDispatchEmailTo(String dispatchEmailTo) {
        this.dispatchEmailTo = dispatchEmailTo;
    }

    public String getCarrierEmailTo() {
        return carrierEmailTo;
    }

    public void setCarrierEmailTo(String carrierEmailTo) {
        this.carrierEmailTo = carrierEmailTo;
    }
}
