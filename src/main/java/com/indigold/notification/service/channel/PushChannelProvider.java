package com.indigold.notification.service.channel;

import com.indigold.notification.entity.Channel;
import com.indigold.notification.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Mock push-notification dispatcher (stands in for FCM/APNs).
 */
@Slf4j
@Component
public class PushChannelProvider implements ChannelProvider {

    @Override
    public Channel supports() {
        return Channel.PUSH;
    }

    @Override
    public void send(User user, String title, String body) {
        // Simulated dispatch - swap this block for a real FCM/APNs call.
        log.info("[PUSH] To user {} | {}: {}", user.getId(), title, body);
    }
}
