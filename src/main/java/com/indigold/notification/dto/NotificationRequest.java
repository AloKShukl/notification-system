package com.indigold.notification.dto;

import com.indigold.notification.entity.Channel;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Set;

/**
 * Incoming payload for the unified notification endpoint.
 * All four fields are required; {@code channels} may request any subset
 * (or all) of the supported channels. Bean Validation annotations make the
 * "required fields must be present" rule declarative and give us automatic
 * 400 responses via {@link com.indigold.notification.exception.GlobalExceptionHandler}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRequest {

    @NotNull(message = "userId is required")
    private Long userId;

    @NotEmpty(message = "title is required")
    @Size(max = 200, message = "title must be at most 200 characters")
    private String title;

    @NotEmpty(message = "body is required")
    @Size(max = 2000, message = "body must be at most 2000 characters")
    private String body;

    @NotEmpty(message = "channels must contain at least one channel")
    private Set<Channel> channels;
}
