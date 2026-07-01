package com.indigold.notification.service.channel;

/**
 * Thrown by a {@link ChannelProvider} when a (simulated) dispatch fails.
 * Deliberately a checked exception: it forces every provider to make a
 * conscious choice about failure handling rather than letting a runtime
 * exception silently propagate.
 */
public class ChannelDeliveryException extends Exception {
    public ChannelDeliveryException(String message) {
        super(message);
    }

    public ChannelDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
