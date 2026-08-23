package com.indigold.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmailEvent {
    private Long historyId;
    private Long userId;
    private String toEmail;
    private String title;
    private String body;
}