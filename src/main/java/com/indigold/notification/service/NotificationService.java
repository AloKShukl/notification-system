package com.indigold.notification.service;

import com.indigold.notification.dto.ChannelResult;
import com.indigold.notification.dto.NotificationRequest;
import com.indigold.notification.dto.NotificationResponse;
import com.indigold.notification.entity.*;
import com.indigold.notification.exception.ResourceNotFoundException;
import com.indigold.notification.repository.NotificationLogRepository;
import com.indigold.notification.repository.UserPreferenceRepository;
import com.indigold.notification.repository.UserRepository;
import com.indigold.notification.service.channel.ChannelDeliveryException;
import com.indigold.notification.service.channel.ChannelProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Central hub described in the assignment: takes a generic notification
 * payload and, for every requested channel, decides whether to dispatch it
 * (respecting user preferences), then records the outcome.
 *
 * Channel providers are injected as a List and indexed by their supported
 * Channel at construction time (Strategy pattern) - this is what lets the
 * routing logic stay a fixed size regardless of how many channels exist.
 */
@Slf4j
@Service
public class NotificationService {

    private final UserRepository userRepository;
    private final UserPreferenceRepository preferenceRepository;
    private final NotificationLogRepository logRepository;
    private final Map<Channel, ChannelProvider> providersByChannel;

    public NotificationService(UserRepository userRepository,
                                UserPreferenceRepository preferenceRepository,
                                NotificationLogRepository logRepository,
                                List<ChannelProvider> providers) {
        this.userRepository = userRepository;
        this.preferenceRepository = preferenceRepository;
        this.logRepository = logRepository;
        this.providersByChannel = providers.stream()
                .collect(Collectors.toMap(ChannelProvider::supports, Function.identity()));
    }

    public NotificationResponse process(NotificationRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No user found with id " + request.getUserId()));

        UserPreference preference = preferenceRepository.findByUserId(user.getId())
                // Fail-open would silently ignore opt-outs; instead default every
                // channel to "not opted in" if no preference row exists yet, so a
                // missing record can never accidentally bypass user consent.
                .orElseGet(() -> {
                    log.warn("No preference record for user {}, defaulting to opted-out on all channels", user.getId());
                    UserPreference fallback = new UserPreference();
                    fallback.setEmailOptIn(false);
                    fallback.setSmsOptIn(false);
                    fallback.setPushOptIn(false);
                    fallback.setInAppOptIn(false);
                    return fallback;
                });

        List<ChannelResult> results = new ArrayList<>();

        for (Channel channel : request.getChannels()) {
            results.add(dispatchToChannel(user, preference, channel, request.getTitle(), request.getBody()));
        }

        return new NotificationResponse(user.getId(), request.getTitle(), results);
    }

    private ChannelResult dispatchToChannel(User user, UserPreference preference, Channel channel,
                                             String title, String body) {
        // 1. Preference check comes first: an opted-out channel must never
        //    reach a provider, no matter what the caller requested.
        if (!preference.isOptedIn(channel)) {
            persistLog(user.getId(), title, body, channel, NotificationStatus.SKIPPED_PREFERENCE, "User has opted out of " + channel);
            return new ChannelResult(channel, NotificationStatus.SKIPPED_PREFERENCE, "Skipped - user opted out");
        }

        ChannelProvider provider = providersByChannel.get(channel);
        if (provider == null) {
            // Defensive: only reachable if a Channel enum value is added without a matching provider bean.
            String reason = "No provider registered for channel " + channel;
            persistLog(user.getId(), title, body, channel, NotificationStatus.FAILED, reason);
            return new ChannelResult(channel, NotificationStatus.FAILED, reason);
        }

        try {
            provider.send(user, title, body);
            persistLog(user.getId(), title, body, channel, NotificationStatus.SUCCESS, null);
            return new ChannelResult(channel, NotificationStatus.SUCCESS, "Dispatched");
        } catch (ChannelDeliveryException ex) {
            log.error("Delivery failed on channel {} for user {}: {}", channel, user.getId(), ex.getMessage());
            persistLog(user.getId(), title, body, channel, NotificationStatus.FAILED, ex.getMessage());
            return new ChannelResult(channel, NotificationStatus.FAILED, ex.getMessage());
        }
    }

    private void persistLog(Long userId, String title, String body, Channel channel,
                             NotificationStatus status, String failureReason) {
        NotificationLog entry = NotificationLog.builder()
                .recipientId(userId)
                .title(title)
                .body(body)
                .channel(channel)
                .status(status)
                .failureReason(failureReason)
                .build();
        logRepository.save(entry);
    }
}
