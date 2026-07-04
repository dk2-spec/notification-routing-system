package com.indigold.notification.service.channel;

import com.indigold.notification.dto.ChannelResult;
import com.indigold.notification.entity.Channel;
import com.indigold.notification.entity.User;

/**
 * Contract every channel provider (Email, SMS, Push, In-App) must implement.
 *
 * Adding a new channel later (e.g. WhatsApp) only requires:
 *   1. Add a value to the Channel enum
 *   2. Add a boolean flag to UserPreference
 *   3. Implement this interface
 *   4. Register the bean - ChannelFactory picks it up automatically
 * No existing code needs to change (Open/Closed Principle).
 */
public interface NotificationChannel {

    /** Which channel this implementation handles. */
    Channel getChannel();

    /**
     * Attempt to dispatch the message. Implementations should never throw -
     * catch provider-specific errors internally and return a FAILED result
     * so one bad channel doesn't abort the others.
     */
    ChannelResult send(User user, String title, String body);
}
