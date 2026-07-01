package com.indigold.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Response returned by POST /api/notifications summarizing what happened
 * per requested channel.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {
    private Long userId;
    private String title;
    private List<ChannelResult> results;
}
