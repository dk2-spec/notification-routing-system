package com.indigold.notification.service.channel;

import com.indigold.notification.dto.ChannelResult;
import com.indigold.notification.entity.Channel;
import com.indigold.notification.entity.DeliveryStatus;
import com.indigold.notification.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Mock in-app notification provider. In production this would write to a
 * "user_notifications" inbox table read by the client app, or push over a
 * websocket to an active session.
 */
@Slf4j
@Component
public class InAppChannel implements NotificationChannel {

    @Override
    public Channel getChannel() {
        return Channel.IN_APP;
    }

    @Override
    public ChannelResult send(User user, String title, String body) {
        try {
            log.info("[IN_APP] For userId {} | {}: {}", user.getId(), title, body);
            return new ChannelResult(Channel.IN_APP, DeliveryStatus.SENT, "In-app notification stored for userId " + user.getId());
        } catch (Exception e) {
            return new ChannelResult(Channel.IN_APP, DeliveryStatus.FAILED, e.getMessage());
        }
    }
}
