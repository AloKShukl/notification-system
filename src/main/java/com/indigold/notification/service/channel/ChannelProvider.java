package com.indigold.notification.service.channel;

import com.indigold.notification.entity.Channel;
import com.indigold.notification.entity.User;

/**
 * Contract every channel-specific dispatcher must satisfy. Each
 * implementation is a Spring bean; {@link com.indigold.notification.service.NotificationService}
 * discovers all of them and picks the right one for each requested channel
 * via {@link #supports(Channel)}. Adding a 5th channel (e.g. WhatsApp)
 * later means writing one new class - no existing code needs to change.
 *
 * These are mock providers: instead of calling a real email/SMS/push
 * gateway, they simulate the dispatch and log it, which is what the
 * assignment asks for ("simulating an email dispatch or logging an SMS
 * transmission to the console").
 */
public interface ChannelProvider {

    Channel supports();

    default boolean supports(Channel channel) {
        return supports() == channel;
    }

    /**
     * Attempt to deliver the message. Returning normally means success;
     * throwing {@link ChannelDeliveryException} means a (simulated) failure
     * that should be recorded as FAILED in the audit log rather than
     * bubbling up as a 500 to the API caller.
     */
    void send(User user, String title, String body) throws ChannelDeliveryException;
}
