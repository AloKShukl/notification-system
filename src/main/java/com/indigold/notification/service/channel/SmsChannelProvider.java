package com.indigold.notification.service.channel;

import com.indigold.notification.entity.Channel;
import com.indigold.notification.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Mock SMS dispatcher (stands in for a Twilio/MSG91-style gateway call).
 */
@Slf4j
@Component
public class SmsChannelProvider implements ChannelProvider {

    @Override
    public Channel supports() {
        return Channel.SMS;
    }

    @Override
    public void send(User user, String title, String body) {
        // Simulated dispatch - swap this block for a real SMS gateway call.
        log.info("[SMS] To user {} | {}: {}", user.getId(), title, body);
    }
}
