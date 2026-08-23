//package com.indigold.notification.service.channel;
//
//import com.indigold.notification.dto.ChannelResult;
//import com.indigold.notification.entity.Channel;
//import com.indigold.notification.entity.DeliveryStatus;
//import com.indigold.notification.entity.User;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.stereotype.Component;

///**
// * Mock email provider. In production this would call something like
// * SendGrid, SES, or an SMTP client - swap the body of send() only.
// */
//@Slf4j
//@Component
//public class EmailChannel implements NotificationChannel {
//
//    @Override
//    public Channel getChannel() {
//        return Channel.EMAIL;
//    }
//
//    @Override
//    public ChannelResult send(User user, String title, String body) {
//        try {
//            if (user.getEmail() == null || user.getEmail().isBlank()) {
//                return new ChannelResult(Channel.EMAIL, DeliveryStatus.FAILED, "User has no email on file");
//            }
//            log.info("[EMAIL] To: {} | Subject: {} | Body: {}", user.getEmail(), title, body);
//            return new ChannelResult(Channel.EMAIL, DeliveryStatus.SENT, "Dispatched to " + user.getEmail());
//        } catch (Exception e) {
//            return new ChannelResult(Channel.EMAIL, DeliveryStatus.FAILED, e.getMessage());
//        }
//    }
//}


package com.indigold.notification.service.channel;

import com.indigold.notification.dto.ChannelResult;
import com.indigold.notification.dto.EmailEvent;
import com.indigold.notification.entity.Channel;
import com.indigold.notification.entity.DeliveryStatus;
import com.indigold.notification.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EmailChannel implements NotificationChannel {

    private final EmailEventProducer emailEventProducer;

    @Override
    public Channel getChannel() {
        return Channel.EMAIL;
    }

    public ChannelResult queue(User user, Long historyId, String title, String body) {
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            return new ChannelResult(Channel.EMAIL, DeliveryStatus.FAILED, "User has no email on file");
        }
        emailEventProducer.publish(new EmailEvent(historyId, user.getId(), user.getEmail(), title, body));
        return new ChannelResult(Channel.EMAIL, DeliveryStatus.QUEUED, "Queued for delivery to " + user.getEmail());
    }

    @Override
    public ChannelResult send(User user, String title, String body) {
        throw new UnsupportedOperationException("EMAIL is dispatched asynchronously via queue(); use that instead.");
    }
}