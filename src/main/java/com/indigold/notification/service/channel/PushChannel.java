package com.indigold.notification.service.channel;

import com.indigold.notification.dto.ChannelResult;
import com.indigold.notification.entity.Channel;
import com.indigold.notification.entity.DeliveryStatus;
import com.indigold.notification.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Mock push notification provider. In production this would call something
 * like Firebase Cloud Messaging (FCM) or APNs.
 */
@Slf4j
@Component
public class PushChannel implements NotificationChannel {

    @Override
    public Channel getChannel() {
        return Channel.PUSH;
    }

    @Override
    public ChannelResult send(User user, String title, String body) {
        try {
            log.info("[PUSH] To userId {} | {}: {}", user.getId(), title, body);
            return new ChannelResult(Channel.PUSH, DeliveryStatus.SENT, "Push sent to userId " + user.getId());
        } catch (Exception e) {
            return new ChannelResult(Channel.PUSH, DeliveryStatus.FAILED, e.getMessage());
        }
    }
}
