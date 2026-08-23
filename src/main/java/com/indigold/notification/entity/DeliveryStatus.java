package com.indigold.notification.entity;

/**
 * Outcome of a single channel dispatch attempt, recorded in notification history.
 */
public enum DeliveryStatus {
    SENT,       // successfully dispatched
    FAILED,     // dispatch was attempted but the provider/mock reported failure
    SKIPPED,
    QUEUED// not dispatched because the user opted out of this channel
}
