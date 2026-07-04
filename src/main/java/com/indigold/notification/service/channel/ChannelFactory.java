package com.indigold.notification.service.channel;

import com.indigold.notification.entity.Channel;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Resolves the correct NotificationChannel implementation for a given
 * Channel enum value. Spring injects every bean implementing
 * NotificationChannel into the list below automatically, so adding a new
 * channel never requires touching this class.
 */
@Component
public class ChannelFactory {

    private final Map<Channel, NotificationChannel> registry = new EnumMap<>(Channel.class);

    public ChannelFactory(List<NotificationChannel> channels) {
        for (NotificationChannel channel : channels) {
            registry.put(channel.getChannel(), channel);
        }
    }

    public Optional<NotificationChannel> get(Channel channel) {
        return Optional.ofNullable(registry.get(channel));
    }
}
