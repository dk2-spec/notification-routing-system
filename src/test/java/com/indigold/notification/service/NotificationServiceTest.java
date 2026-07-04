package com.indigold.notification.service;

import com.indigold.notification.dto.ChannelResult;
import com.indigold.notification.dto.NotificationRequest;
import com.indigold.notification.dto.NotificationResponse;
import com.indigold.notification.entity.*;
import com.indigold.notification.exception.ResourceNotFoundException;
import com.indigold.notification.repository.NotificationHistoryRepository;
import com.indigold.notification.repository.UserPreferenceRepository;
import com.indigold.notification.repository.UserRepository;
import com.indigold.notification.service.channel.ChannelFactory;
import com.indigold.notification.service.channel.EmailChannel;
import com.indigold.notification.service.channel.NotificationChannel;
import com.indigold.notification.service.channel.SmsChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the core routing + preference-enforcement logic in
 * NotificationService. ChannelFactory and the repositories are mocked so
 * these tests run without a database or Spring context.
 */
@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserPreferenceRepository userPreferenceRepository;

    @Mock
    private NotificationHistoryRepository historyRepository;

    @Mock
    private ChannelFactory channelFactory;

    @InjectMocks
    private NotificationService notificationService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(1L)
                .username("alice")
                .email("alice@example.com")
                .phoneNumber("+15550001111")
                .build();
    }

    @Test
    void dispatchesToAllRequestedChannelsWhenAllOptedIn() {
        UserPreference preference = UserPreference.builder()
                .user(user).emailEnabled(true).smsEnabled(true).pushEnabled(true).inAppEnabled(true)
                .build();

        NotificationChannel emailProvider = mock(NotificationChannel.class);
        when(emailProvider.send(any(), any(), any()))
                .thenReturn(new ChannelResult(Channel.EMAIL, DeliveryStatus.SENT, "ok"));

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userPreferenceRepository.findByUserId(1L)).thenReturn(Optional.of(preference));
        when(channelFactory.get(Channel.EMAIL)).thenReturn(Optional.of(emailProvider));

        NotificationRequest request = new NotificationRequest(1L, "Hello", "World", Set.of(Channel.EMAIL));
        NotificationResponse response = notificationService.dispatch(request);

        assertThat(response.getResults()).hasSize(1);
        assertThat(response.getResults().get(0).getStatus()).isEqualTo(DeliveryStatus.SENT);
        verify(historyRepository, times(1)).save(any(NotificationHistory.class));
    }

    @Test
    void skipsChannelWhenUserHasOptedOut() {
        // bob-style preference: opted OUT of SMS
        UserPreference preference = UserPreference.builder()
                .user(user).emailEnabled(true).smsEnabled(false).pushEnabled(true).inAppEnabled(true)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userPreferenceRepository.findByUserId(1L)).thenReturn(Optional.of(preference));

        NotificationRequest request = new NotificationRequest(1L, "Hello", "World", Set.of(Channel.SMS));
        NotificationResponse response = notificationService.dispatch(request);

        ChannelResult result = response.getResults().get(0);
        assertThat(result.getChannel()).isEqualTo(Channel.SMS);
        assertThat(result.getStatus()).isEqualTo(DeliveryStatus.SKIPPED);

        // The SMS provider must never be looked up/invoked once the user opted out.
        verify(channelFactory, never()).get(Channel.SMS);

        // Skipped attempts still get logged to history for auditing.
        verify(historyRepository, times(1)).save(any(NotificationHistory.class));
    }

    @Test
    void mixedChannelsRespectPreferencesIndependently() {
        UserPreference preference = UserPreference.builder()
                .user(user).emailEnabled(true).smsEnabled(false).pushEnabled(true).inAppEnabled(true)
                .build();

        NotificationChannel emailProvider = mock(NotificationChannel.class);
        when(emailProvider.send(any(), any(), any()))
                .thenReturn(new ChannelResult(Channel.EMAIL, DeliveryStatus.SENT, "ok"));

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userPreferenceRepository.findByUserId(1L)).thenReturn(Optional.of(preference));
        when(channelFactory.get(Channel.EMAIL)).thenReturn(Optional.of(emailProvider));

        NotificationRequest request = new NotificationRequest(
                1L, "Hello", "World", Set.of(Channel.EMAIL, Channel.SMS));
        NotificationResponse response = notificationService.dispatch(request);

        assertThat(response.getResults()).hasSize(2);

        ChannelResult emailResult = response.getResults().stream()
                .filter(r -> r.getChannel() == Channel.EMAIL).findFirst().orElseThrow();
        ChannelResult smsResult = response.getResults().stream()
                .filter(r -> r.getChannel() == Channel.SMS).findFirst().orElseThrow();

        assertThat(emailResult.getStatus()).isEqualTo(DeliveryStatus.SENT);
        assertThat(smsResult.getStatus()).isEqualTo(DeliveryStatus.SKIPPED);

        verify(historyRepository, times(2)).save(any(NotificationHistory.class));
    }

    @Test
    void throwsWhenUserDoesNotExist() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        NotificationRequest request = new NotificationRequest(99L, "Hi", "Body", Set.of(Channel.EMAIL));

        assertThrows(ResourceNotFoundException.class, () -> notificationService.dispatch(request));
        verifyNoInteractions(historyRepository);
    }

    @Test
    void reportsFailedWhenNoProviderRegisteredForChannel() {
        UserPreference preference = UserPreference.builder()
                .user(user).emailEnabled(true).smsEnabled(true).pushEnabled(true).inAppEnabled(true)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userPreferenceRepository.findByUserId(1L)).thenReturn(Optional.of(preference));
        when(channelFactory.get(Channel.PUSH)).thenReturn(Optional.empty());

        NotificationRequest request = new NotificationRequest(1L, "Hi", "Body", Set.of(Channel.PUSH));
        NotificationResponse response = notificationService.dispatch(request);

        assertThat(response.getResults().get(0).getStatus()).isEqualTo(DeliveryStatus.FAILED);
    }

    @Test
    void createsDefaultOptedInPreferenceWhenNoneExists() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userPreferenceRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(userPreferenceRepository.save(any(UserPreference.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        NotificationChannel emailProvider = mock(NotificationChannel.class);
        when(emailProvider.send(any(), any(), any()))
                .thenReturn(new ChannelResult(Channel.EMAIL, DeliveryStatus.SENT, "ok"));
        when(channelFactory.get(Channel.EMAIL)).thenReturn(Optional.of(emailProvider));

        NotificationRequest request = new NotificationRequest(1L, "Hi", "Body", Set.of(Channel.EMAIL));
        NotificationResponse response = notificationService.dispatch(request);

        assertThat(response.getResults().get(0).getStatus()).isEqualTo(DeliveryStatus.SENT);
        verify(userPreferenceRepository, times(1)).save(any(UserPreference.class));
    }
}
