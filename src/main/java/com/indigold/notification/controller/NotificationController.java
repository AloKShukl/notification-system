package com.indigold.notification.controller;

import com.indigold.notification.dto.NotificationRequest;
import com.indigold.notification.dto.NotificationResponse;
import com.indigold.notification.entity.NotificationLog;
import com.indigold.notification.repository.NotificationLogRepository;
import com.indigold.notification.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Single REST entry point for all outbound notifications, as required by
 * the assignment ("Expose a single REST endpoint..."). A secondary GET
 * endpoint exposes the audit history per user, useful for verifying the
 * routing/preference logic manually with curl/Postman.
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationLogRepository logRepository;

    @PostMapping
    public ResponseEntity<NotificationResponse> send(@Valid @RequestBody NotificationRequest request) {
        NotificationResponse response = notificationService.process(request);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @GetMapping("/history/{userId}")
    public ResponseEntity<List<NotificationLog>> history(@PathVariable Long userId) {
        return ResponseEntity.ok(logRepository.findByRecipientIdOrderByTimestampDesc(userId));
    }
}
