package com.indigold.notification.service;

import com.indigold.notification.dto.ChannelResult;
import com.indigold.notification.dto.NotificationHistoryResponse;
import com.indigold.notification.dto.NotificationRequest;
import com.indigold.notification.dto.NotificationResponse;
import com.indigold.notification.entity.*;
import com.indigold.notification.exception.ResourceNotFoundException;
import com.indigold.notification.repository.NotificationHistoryRepository;
import com.indigold.notification.repository.UserPreferenceRepository;
import com.indigold.notification.repository.UserRepository;
import com.indigold.notification.service.channel.ChannelFactory;
import com.indigold.notification.service.channel.NotificationChannel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Central hub: takes a NotificationRequest, checks each requested channel
 * against the user's preferences, dispatches through the right provider,
 * and logs every outcome (sent / failed / skipped) to notification_history.
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final UserRepository userRepository;
    private final UserPreferenceRepository userPreferenceRepository;
    private final NotificationHistoryRepository historyRepository;
    private final ChannelFactory channelFactory;

    public NotificationResponse dispatch(NotificationRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: id=" + request.getUserId()));

        UserPreference preference = userPreferenceRepository.findByUserId(user.getId())
                .orElseGet(() -> defaultPreference(user));

        List<ChannelResult> results = new ArrayList<>();

        for (Channel channel : request.getChannels()) {
            ChannelResult result = routeOne(user, preference, channel, request.getTitle(), request.getBody());
            results.add(result);
            persistHistory(user, request, channel, result);
        }

        return new NotificationResponse(user.getId(), request.getTitle(), results);
    }

    /**
     * Routes a single channel: checks opt-in first, then delegates to the
     * matching provider. This is the method the "respect user preferences"
     * requirement hinges on - if opted out, we never touch the provider.
     */
    private ChannelResult routeOne(User user, UserPreference preference, Channel channel, String title, String body) {
        if (!preference.isOptedIn(channel)) {
            return new ChannelResult(channel, DeliveryStatus.SKIPPED, "User has opted out of " + channel);
        }

        NotificationChannel provider = channelFactory.get(channel)
                .orElse(null);

        if (provider == null) {
            return new ChannelResult(channel, DeliveryStatus.FAILED, "No provider registered for " + channel);
        }

        return provider.send(user, title, body);
    }

    private void persistHistory(User user, NotificationRequest request, Channel channel, ChannelResult result) {
        NotificationHistory record = NotificationHistory.builder()
                .user(user)
                .title(request.getTitle())
                .body(request.getBody())
                .channel(channel)
                .status(result.getStatus())
                .statusDetail(result.getDetail())
                .build();
        historyRepository.save(record);
    }

    /** If a user somehow has no preference row yet, default everything to opted-in. */
    private UserPreference defaultPreference(User user) {
        UserPreference pref = UserPreference.builder()
                .user(user)
                .emailEnabled(true)
                .smsEnabled(true)
                .pushEnabled(true)
                .inAppEnabled(true)
                .build();
        return userPreferenceRepository.save(pref);
    }

    public List<NotificationHistoryResponse> getHistoryForUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found: id=" + userId);
        }
        return historyRepository.findByUserIdOrderByTimestampDesc(userId).stream()
                .map(h -> new NotificationHistoryResponse(
                        h.getId(),
                        userId,
                        h.getTitle(),
                        h.getBody(),
                        h.getChannel(),
                        h.getStatus(),
                        h.getStatusDetail(),
                        h.getTimestamp()
                ))
                .toList();
    }
}
