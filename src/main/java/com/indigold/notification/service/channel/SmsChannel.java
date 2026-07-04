package com.indigold.notification.service.channel;

import com.indigold.notification.dto.ChannelResult;
import com.indigold.notification.entity.Channel;
import com.indigold.notification.entity.DeliveryStatus;
import com.indigold.notification.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Mock SMS provider. In production this would call something like
 * Twilio or an SMS gateway API.
 */
@Slf4j
@Component
public class SmsChannel implements NotificationChannel {

    @Override
    public Channel getChannel() {
        return Channel.SMS;
    }

    @Override
    public ChannelResult send(User user, String title, String body) {
        try {
            if (user.getPhoneNumber() == null || user.getPhoneNumber().isBlank()) {
                return new ChannelResult(Channel.SMS, DeliveryStatus.FAILED, "User has no phone number on file");
            }
            log.info("[SMS] To: {} | {}: {}", user.getPhoneNumber(), title, body);
            return new ChannelResult(Channel.SMS, DeliveryStatus.SENT, "Dispatched to " + user.getPhoneNumber());
        } catch (Exception e) {
            return new ChannelResult(Channel.SMS, DeliveryStatus.FAILED, e.getMessage());
        }
    }
}
