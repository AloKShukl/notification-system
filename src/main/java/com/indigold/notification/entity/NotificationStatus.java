package com.indigold.notification.entity;

/**
 * Outcome of a single channel dispatch attempt, recorded in the audit log.
 */
public enum NotificationStatus {
    SUCCESS,
    FAILED,
    SKIPPED_PREFERENCE // user had opted out of this channel
}
