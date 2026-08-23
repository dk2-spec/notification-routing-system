//package com.indigold.notification.service.channel;
//
//import com.indigold.notification.dto.EmailEvent;
//import com.indigold.notification.entity.DeliveryStatus;
//import com.indigold.notification.repository.NotificationHistoryRepository;
//import com.sendgrid.Method;
//import com.sendgrid.Request;
//import com.sendgrid.Response;
//import com.sendgrid.SendGrid;
//import com.sendgrid.helpers.mail.Mail;
//import com.sendgrid.helpers.mail.objects.Content;
//import com.sendgrid.helpers.mail.objects.Email;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.kafka.annotation.KafkaListener;
//import org.springframework.stereotype.Component;
//
//@Slf4j
//@Component
//@RequiredArgsConstructor
//public class EmailEventListener {
//
//    private final NotificationHistoryRepository historyRepository;
//    private final SendGrid sendGrid;
//
//    @Value("${sendgrid.from.email}")
//    private String fromEmail;
//
//    @KafkaListener(topics = "email-notifications", groupId = "notification-email-group")
//    public void handle(EmailEvent event) {
//        log.info("[KAFKA CONSUMER] Received email event for historyId={}", event.getHistoryId());
//
//        boolean success = actuallySendEmail(event);
//
//        historyRepository.findById(event.getHistoryId()).ifPresent(history -> {
//            history.setStatus(success ? DeliveryStatus.SENT : DeliveryStatus.FAILED);
//            history.setStatusDetail(success ? "Delivered to " + event.getToEmail() : "SendGrid send failed");
//            historyRepository.save(history);
//        });
//    }
//
//    private boolean actuallySendEmail(EmailEvent event) {
//        try {
//            Email from = new Email(fromEmail);
//            Email to = new Email(event.getToEmail());
//            Content content = new Content("text/plain", event.getBody());
//            Mail mail = new Mail(from, event.getTitle(), to, content);
//
//            Request request = new Request();
//            request.setMethod(Method.POST);
//            request.setEndpoint("mail/send");
//            request.setBody(mail.build());
//
//            Response response = sendGrid.api(request);
//
//            boolean success = response.getStatusCode() >= 200 && response.getStatusCode() < 300;
//            log.info("[EMAIL] SendGrid status {} for {}", response.getStatusCode(), event.getToEmail());
//            return success;
//        } catch (Exception e) {
//            log.error("[EMAIL] Failed to send to {}: {}", event.getToEmail(), e.getMessage());
//            return false;
//        }
//    }
//}

package com.indigold.notification.service.channel;

import com.indigold.notification.dto.ChannelResult;
import com.indigold.notification.dto.EmailEvent;
import com.indigold.notification.entity.Channel;
import com.indigold.notification.entity.DeliveryStatus;
import com.indigold.notification.repository.NotificationHistoryRepository;
import com.sendgrid.Method;
import com.sendgrid.Request;
import com.sendgrid.Response;
import com.sendgrid.SendGrid;
import com.sendgrid.helpers.mail.Mail;
import com.sendgrid.helpers.mail.objects.Content;
import com.sendgrid.helpers.mail.objects.Email;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailEventListener {

    private final NotificationHistoryRepository historyRepository;
    private final SendGrid sendGrid;
    private final SimpMessagingTemplate messagingTemplate;

    @Value("${sendgrid.from.email}")
    private String fromEmail;

    @KafkaListener(topics = "email-notifications", groupId = "notification-email-group")
    public void handle(EmailEvent event) {
        log.info("[KAFKA CONSUMER] Received email event for historyId={}", event.getHistoryId());

        boolean success = actuallySendEmail(event);
        DeliveryStatus finalStatus = success ? DeliveryStatus.SENT : DeliveryStatus.FAILED;
        String detail = success ? "Delivered to " + event.getToEmail() : "SendGrid send failed";

        historyRepository.findById(event.getHistoryId()).ifPresent(history -> {
            history.setStatus(finalStatus);
            history.setStatusDetail(detail);
            historyRepository.save(history);
        });

        messagingTemplate.convertAndSend(
                "/topic/notifications/" + event.getUserId(),
                new ChannelResult(Channel.EMAIL, finalStatus, detail)
        );
        log.info("[WEBSOCKET] Pushed update to /topic/notifications/{}", event.getUserId());
    }

    private boolean actuallySendEmail(EmailEvent event) {
        try {
            Email from = new Email(fromEmail);
            Email to = new Email(event.getToEmail());
            Content content = new Content("text/plain", event.getBody());
            Mail mail = new Mail(from, event.getTitle(), to, content);

            Request request = new Request();
            request.setMethod(Method.POST);
            request.setEndpoint("mail/send");
            request.setBody(mail.build());

            Response response = sendGrid.api(request);
            boolean success = response.getStatusCode() >= 200 && response.getStatusCode() < 300;
            log.info("[EMAIL] SendGrid status {} for {}", response.getStatusCode(), event.getToEmail());
            return success;
        } catch (Exception e) {
            log.error("[EMAIL] Failed to send to {}: {}", event.getToEmail(), e.getMessage());
            return false;
        }
    }
}