package com.indigold.notification.dto;

import com.indigold.notification.entity.Channel;
import com.indigold.notification.entity.DeliveryStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Result of dispatching (or skipping) a single channel for a request.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChannelResult {
    private Channel channel;
    private DeliveryStatus status;
    private String detail;
}
