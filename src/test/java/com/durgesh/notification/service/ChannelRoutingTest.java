package com.durgesh.notification.service;

import com.durgesh.notification.dto.ChannelResult;
import com.durgesh.notification.entity.Channel;
import com.durgesh.notification.entity.DeliveryStatus;
import com.durgesh.notification.entity.User;
import com.durgesh.notification.entity.UserPreference;
import com.durgesh.notification.service.channel.*;
import com.indigold.notification.service.channel.*;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for individual channel providers and the UserPreference
 * opt-in lookup, independent of the Spring context.
 */
class ChannelRoutingTest {

    @Test
    void userPreferenceReflectsOptInStatusPerChannel() {
        UserPreference preference = UserPreference.builder()
                .emailEnabled(true)
                .smsEnabled(false)
                .pushEnabled(true)
                .inAppEnabled(false)
                .build();

        assertThat(preference.isOptedIn(Channel.EMAIL)).isTrue();
        assertThat(preference.isOptedIn(Channel.SMS)).isFalse();
        assertThat(preference.isOptedIn(Channel.PUSH)).isTrue();
        assertThat(preference.isOptedIn(Channel.IN_APP)).isFalse();
    }

    @Test
    void emailChannelFailsGracefullyWhenNoEmailOnFile() {
        User user = User.builder().id(1L).username("noemail").build(); // email is null
        EmailChannel emailChannel = new EmailChannel();

        ChannelResult result = emailChannel.send(user, "Title", "Body");

        assertThat(result.getChannel()).isEqualTo(Channel.EMAIL);
        assertThat(result.getStatus()).isEqualTo(DeliveryStatus.FAILED);
    }

    @Test
    void emailChannelSucceedsWhenEmailPresent() {
        User user = User.builder().id(1L).username("alice").email("alice@example.com").build();
        EmailChannel emailChannel = new EmailChannel();

        ChannelResult result = emailChannel.send(user, "Title", "Body");

        assertThat(result.getStatus()).isEqualTo(DeliveryStatus.SENT);
    }

    @Test
    void smsChannelFailsGracefullyWhenNoPhoneOnFile() {
        User user = User.builder().id(1L).username("nophone").email("x@example.com").build(); // phone is null
        SmsChannel smsChannel = new SmsChannel();

        ChannelResult result = smsChannel.send(user, "Title", "Body");

        assertThat(result.getStatus()).isEqualTo(DeliveryStatus.FAILED);
    }

    @Test
    void smsChannelSucceedsWhenPhonePresent() {
        User user = User.builder().id(1L).username("bob").phoneNumber("+15551234567").build();
        SmsChannel smsChannel = new SmsChannel();

        ChannelResult result = smsChannel.send(user, "Title", "Body");

        assertThat(result.getStatus()).isEqualTo(DeliveryStatus.SENT);
    }

    @Test
    void pushAndInAppChannelsAlwaysSucceedInMock() {
        User user = User.builder().id(1L).username("carol").build();

        ChannelResult pushResult = new PushChannel().send(user, "Title", "Body");
        ChannelResult inAppResult = new InAppChannel().send(user, "Title", "Body");

        assertThat(pushResult.getStatus()).isEqualTo(DeliveryStatus.SENT);
        assertThat(inAppResult.getStatus()).isEqualTo(DeliveryStatus.SENT);
    }

    @Test
    void channelFactoryResolvesCorrectProviderPerChannel() {
        ChannelFactory factory = new ChannelFactory(java.util.List.of(
                new EmailChannel(), new SmsChannel(), new PushChannel(), new InAppChannel()
        ));

        assertThat(factory.get(Channel.EMAIL)).isPresent();
        assertThat(factory.get(Channel.EMAIL).get()).isInstanceOf(EmailChannel.class);
        assertThat(factory.get(Channel.SMS).get()).isInstanceOf(SmsChannel.class);
        assertThat(factory.get(Channel.PUSH).get()).isInstanceOf(PushChannel.class);
        assertThat(factory.get(Channel.IN_APP).get()).isInstanceOf(InAppChannel.class);
    }
}
