package com.indigold.notification.service.channel;

import com.indigold.notification.config.KafkaTopicConfig;
import com.indigold.notification.dto.EmailEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailEventProducer {

    private final KafkaTemplate<String, EmailEvent> kafkaTemplate;

    public void publish(EmailEvent event) {
        kafkaTemplate.send(KafkaTopicConfig.EMAIL_TOPIC, event.getUserId().toString(), event);
        log.info("[KAFKA] Published email event for historyId={}, to={}", event.getHistoryId(), event.getToEmail());
    }
}