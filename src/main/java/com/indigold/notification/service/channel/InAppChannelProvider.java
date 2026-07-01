package com.indigold.notification.service.channel;

import com.indigold.notification.entity.Channel;
import com.indigold.notification.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Mock in-app dispatcher. In a real system this would write to a
 * "user inbox" table or push over a WebSocket; here it's logged, since the
 * NotificationLog table already gives us durable persistence of the event.
 */
@Slf4j
@Component
public class InAppChannelProvider implements ChannelProvider {

    @Override
    public Channel supports() {
        return Channel.IN_APP;
    }

    @Override
    public void send(User user, String title, String body) {
        // Simulated dispatch - swap this block for a real in-app inbox/WebSocket write.
        log.info("[IN_APP] To user {} | {}: {}", user.getId(), title, body);
    }
}
