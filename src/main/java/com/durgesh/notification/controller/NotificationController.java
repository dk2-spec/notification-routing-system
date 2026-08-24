package com.durgesh.notification.controller;

import com.durgesh.notification.dto.NotificationHistoryResponse;
import com.durgesh.notification.dto.NotificationRequest;
import com.durgesh.notification.dto.NotificationResponse;
import com.durgesh.notification.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * Unified entry point for all outbound notifications.
     * POST /api/notifications
     */
    @PostMapping
    public ResponseEntity<NotificationResponse> send(@Valid @RequestBody NotificationRequest request) {
        NotificationResponse response = notificationService.dispatch(request);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    /**
     * Audit trail for a given user.
     * GET /api/notifications/history/{userId}
     */
    @GetMapping("/history/{userId}")
    public ResponseEntity<List<NotificationHistoryResponse>> history(@PathVariable Long userId) {
        return ResponseEntity.ok(notificationService.getHistoryForUser(userId));
    }
}
