package com.durgesh.notification.service.channel;

import com.durgesh.notification.dto.ChannelResult;
import com.durgesh.notification.entity.Channel;
import com.durgesh.notification.entity.DeliveryStatus;
import com.durgesh.notification.entity.User;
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
