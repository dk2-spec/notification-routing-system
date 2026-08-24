//package com.indigold.notification.service;
//
//import com.indigold.notification.dto.ChannelResult;
//import com.indigold.notification.dto.NotificationHistoryResponse;
//import com.indigold.notification.dto.NotificationRequest;
//import com.indigold.notification.dto.NotificationResponse;
//import com.indigold.notification.entity.*;
//import com.indigold.notification.exception.ResourceNotFoundException;
//import com.indigold.notification.repository.NotificationHistoryRepository;
//import com.indigold.notification.repository.UserPreferenceRepository;
//import com.indigold.notification.repository.UserRepository;
//import com.indigold.notification.service.channel.ChannelFactory;
//import com.indigold.notification.service.channel.NotificationChannel;
//import lombok.RequiredArgsConstructor;
//import org.springframework.stereotype.Service;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * Central hub: takes a NotificationRequest, checks each requested channel
// * against the user's preferences, dispatches through the right provider,
// * and logs every outcome (sent / failed / skipped) to notification_history.
// */
//@Service
//@RequiredArgsConstructor
//public class NotificationService {
//
//    private final UserRepository userRepository;
//    private final UserPreferenceRepository userPreferenceRepository;
//    private final NotificationHistoryRepository historyRepository;
//    private final ChannelFactory channelFactory;
//
//    public NotificationResponse dispatch(NotificationRequest request) {
//        User user = userRepository.findById(request.getUserId())
//                .orElseThrow(() -> new ResourceNotFoundException("User not found: id=" + request.getUserId()));
//
//        UserPreference preference = userPreferenceRepository.findByUserId(user.getId())
//                .orElseGet(() -> defaultPreference(user));
//
//        List<ChannelResult> results = new ArrayList<>();
//
//        for (Channel channel : request.getChannels()) {
//            ChannelResult result = routeOne(user, preference, channel, request.getTitle(), request.getBody());
//            results.add(result);
//            persistHistory(user, request, channel, result);
//        }
//
//        return new NotificationResponse(user.getId(), request.getTitle(), results);
//    }
//
//    /**
//     * Routes a single channel: checks opt-in first, then delegates to the
//     * matching provider. This is the method the "respect user preferences"
//     * requirement hinges on - if opted out, we never touch the provider.
//     */
//    private ChannelResult routeOne(User user, UserPreference preference, Channel channel, String title, String body) {
//        if (!preference.isOptedIn(channel)) {
//            return new ChannelResult(channel, DeliveryStatus.SKIPPED, "User has opted out of " + channel);
//        }
//
//        NotificationChannel provider = channelFactory.get(channel)
//                .orElse(null);
//
//        if (provider == null) {
//            return new ChannelResult(channel, DeliveryStatus.FAILED, "No provider registered for " + channel);
//        }
//
//        return provider.send(user, title, body);
//    }
//
//    private void persistHistory(User user, NotificationRequest request, Channel channel, ChannelResult result) {
//        NotificationHistory record = NotificationHistory.builder()
//                .user(user)
//                .title(request.getTitle())
//                .body(request.getBody())
//                .channel(channel)
//                .status(result.getStatus())
//                .statusDetail(result.getDetail())
//                .build();
//        historyRepository.save(record);
//    }
//
//    /** If a user somehow has no preference row yet, default everything to opted-in. */
//    private UserPreference defaultPreference(User user) {
//        UserPreference pref = UserPreference.builder()
//                .user(user)
//                .emailEnabled(true)
//                .smsEnabled(true)
//                .pushEnabled(true)
//                .inAppEnabled(true)
//                .build();
//        return userPreferenceRepository.save(pref);
//    }
//
//    public List<NotificationHistoryResponse> getHistoryForUser(Long userId) {
//        if (!userRepository.existsById(userId)) {
//            throw new ResourceNotFoundException("User not found: id=" + userId);
//        }
//        return historyRepository.findByUserIdOrderByTimestampDesc(userId).stream()
//                .map(h -> new NotificationHistoryResponse(
//                        h.getId(),
//                        userId,
//                        h.getTitle(),
//                        h.getBody(),
//                        h.getChannel(),
//                        h.getStatus(),
//                        h.getStatusDetail(),
//                        h.getTimestamp()
//                ))
//                .toList();
//    }
//}



package com.durgesh.notification.service;

import com.durgesh.notification.dto.ChannelResult;
import com.durgesh.notification.dto.NotificationHistoryResponse;
import com.durgesh.notification.dto.NotificationRequest;
import com.durgesh.notification.dto.NotificationResponse;
import com.durgesh.notification.entity.*;
import com.durgesh.notification.entity.*;
import com.durgesh.notification.exception.ResourceNotFoundException;
import com.durgesh.notification.repository.NotificationHistoryRepository;
import com.durgesh.notification.repository.UserPreferenceRepository;
import com.durgesh.notification.repository.UserRepository;
import com.durgesh.notification.service.channel.ChannelFactory;
import com.durgesh.notification.service.channel.EmailChannel;
import com.durgesh.notification.service.channel.NotificationChannel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Central hub: takes a NotificationRequest, checks each requested channel
 * against the user's preferences, dispatches through the right provider,
 * and logs every outcome (sent / failed / skipped / queued) to
 * notification_history. EMAIL is dispatched asynchronously via Kafka;
 * all other channels remain synchronous.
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
            NotificationHistory placeholder = NotificationHistory.builder()
                    .user(user)
                    .title(request.getTitle())
                    .body(request.getBody())
                    .channel(channel)
                    .status(DeliveryStatus.QUEUED)
                    .statusDetail("Processing")
                    .build();
            placeholder = historyRepository.save(placeholder);

            ChannelResult result = routeOne(user, preference, channel, request.getTitle(), request.getBody(), placeholder.getId());
            results.add(result);

            if (channel != Channel.EMAIL) {
                placeholder.setStatus(result.getStatus());
                placeholder.setStatusDetail(result.getDetail());
                historyRepository.save(placeholder);
            }
        }

        return new NotificationResponse(user.getId(), request.getTitle(), results);
    }

    /**
     * Routes a single channel: checks opt-in first, then delegates to the
     * matching provider. EMAIL is handed off to Kafka via EmailChannel.queue();
     * every other channel still dispatches synchronously through send().
     */
    private ChannelResult routeOne(User user, UserPreference preference, Channel channel, String title, String body, Long historyId) {
        if (!preference.isOptedIn(channel)) {
            return new ChannelResult(channel, DeliveryStatus.SKIPPED, "User has opted out of " + channel);
        }

        if (channel == Channel.EMAIL) {
            EmailChannel emailChannel = (EmailChannel) channelFactory.get(Channel.EMAIL)
                    .orElseThrow(() -> new IllegalStateException("EmailChannel not registered"));
            return emailChannel.queue(user, historyId, title, body);
        }

        NotificationChannel provider = channelFactory.get(channel).orElse(null);
        if (provider == null) {
            return new ChannelResult(channel, DeliveryStatus.FAILED, "No provider registered for " + channel);
        }

        return provider.send(user, title, body);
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