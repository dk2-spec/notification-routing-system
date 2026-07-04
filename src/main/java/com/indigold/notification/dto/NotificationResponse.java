package com.indigold.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Aggregate response for the whole notification request, one ChannelResult
 * per requested channel.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {
    private Long userId;
    private String title;
    private List<ChannelResult> results;
}
