package com.indigold.notification.service.channel;

import com.indigold.notification.entity.Channel;
import com.indigold.notification.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Mock email dispatcher. In a real system this would call an ESP (SES,
 * SendGrid, etc.) via SDK/HTTP; here it simulates the call and logs it,
 * which keeps the assignment runnable without real credentials.
 */
@Slf4j
@Component
public class EmailChannelProvider implements ChannelProvider {

    @Override
    public Channel supports() {
        return Channel.EMAIL;
    }

    @Override
    public void send(User user, String title, String body) throws ChannelDeliveryException {
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new ChannelDeliveryException("User " + user.getId() + " has no email address on file");
        }
        // Simulated dispatch - swap this block for a real ESP call.
        log.info("[EMAIL] To: {} | Subject: {} | Body: {}", user.getEmail(), title, body);
    }
}
