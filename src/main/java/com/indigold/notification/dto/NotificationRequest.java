package com.indigold.notification.dto;

import com.indigold.notification.entity.Channel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

/**
 * Incoming payload for the unified notification endpoint.
 *
 * Example:
 * {
 *   "userId": 1,
 *   "title": "Order Shipped",
 *   "body": "Your order #4521 has shipped.",
 *   "channels": ["EMAIL", "SMS", "PUSH"]
 * }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRequest {

    @NotNull(message = "userId is required")
    private Long userId;

    @NotBlank(message = "title is required")
    private String title;

    @NotBlank(message = "body is required")
    private String body;

    @NotEmpty(message = "channels must contain at least one channel")
    private Set<Channel> channels;
}
