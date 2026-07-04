package com.indigold.notification.service.channel;

import com.indigold.notification.dto.ChannelResult;
import com.indigold.notification.entity.Channel;
import com.indigold.notification.entity.DeliveryStatus;
import com.indigold.notification.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Mock email provider. In production this would call something like
 * SendGrid, SES, or an SMTP client - swap the body of send() only.
 */
@Slf4j
@Component
public class EmailChannel implements NotificationChannel {

    @Override
    public Channel getChannel() {
        return Channel.EMAIL;
    }

    @Override
    public ChannelResult send(User user, String title, String body) {
        try {
            if (user.getEmail() == null || user.getEmail().isBlank()) {
                return new ChannelResult(Channel.EMAIL, DeliveryStatus.FAILED, "User has no email on file");
            }
            log.info("[EMAIL] To: {} | Subject: {} | Body: {}", user.getEmail(), title, body);
            return new ChannelResult(Channel.EMAIL, DeliveryStatus.SENT, "Dispatched to " + user.getEmail());
        } catch (Exception e) {
            return new ChannelResult(Channel.EMAIL, DeliveryStatus.FAILED, e.getMessage());
        }
    }
}
