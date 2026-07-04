package com.indigold.notification.dto;

import com.indigold.notification.entity.Channel;
import com.indigold.notification.entity.DeliveryStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Read-only view of a NotificationHistory row for API responses.
 *
 * We deliberately don't return the NotificationHistory entity directly from
 * the controller: its "user" field is a lazy @ManyToOne, and once the
 * Hibernate session closes, Jackson tries to serialize the lazy-loading
 * proxy (a ByteBuddy-generated class) instead of a real User, which throws
 * "Type definition error: ByteBuddyInterceptor". Mapping to a flat DTO with
 * just recipientId avoids touching the proxy at all.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationHistoryResponse {
    private Long id;
    private Long recipientId;
    private String title;
    private String body;
    private Channel channel;
    private DeliveryStatus status;
    private String statusDetail;
    private LocalDateTime timestamp;
}
