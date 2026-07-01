package com.indigold.notification.dto;

import com.indigold.notification.entity.Channel;
import com.indigold.notification.entity.NotificationStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Per-channel outcome returned to the API caller so they can see, at a
 * glance, what happened on every requested channel (dispatched, skipped
 * because of preference, or failed).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChannelResult {
    private Channel channel;
    private NotificationStatus status;
    private String detail;
}
