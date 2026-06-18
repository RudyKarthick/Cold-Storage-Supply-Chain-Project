package com.cco.notification.delivery;

import com.cco.notification.config.NotificationProperties;
import com.cco.notification.domain.model.CarrierNotification;
import com.cco.notification.domain.model.ColdChainAlert;
import com.cco.notification.domain.model.DeliveryReceipt;
import com.cco.notification.domain.model.NotificationChannel;
import com.cco.notification.domain.port.DeliveryChannelPort;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class EmailDeliveryChannel implements DeliveryChannelPort {

    private final JavaMailSender mailSender;
    private final NotificationProperties properties;

    public EmailDeliveryChannel(JavaMailSender mailSender, NotificationProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public DeliveryReceipt sendColdChainAlert(ColdChainAlert alert) {
        return send(alert.alertId(), properties.getDispatchEmailTo(),
                "Cold-chain alert " + alert.severity(), alert.reason());
    }

    @Override
    public DeliveryReceipt sendCarrierNotification(CarrierNotification notification) {
        return send(notification.notificationId(), properties.getCarrierEmailTo(),
                "Carrier action required", notification.message());
    }

    private DeliveryReceipt send(String notificationId, String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(properties.getEmailFrom());
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            return DeliveryReceipt.delivered(notificationId, channel(), "SMTP delivery accepted");
        } catch (MailException e) {
            return DeliveryReceipt.failed(notificationId, channel(), e.getMessage());
        }
    }
}
