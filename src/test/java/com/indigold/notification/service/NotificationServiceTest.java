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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the core routing/preference engine, using Mockito so no
 * Spring context or database is needed - fast, isolated verification of
 * the business rules the assignment explicitly asks to have tested:
 *   1. opted-out channels are always skipped, even if requested
 *   2. opted-in channels get dispatched to the matching provider
 *   3. every attempt (success, skip, failure) is written to the audit log
 *   4. unknown users are rejected
 */
class NotificationServiceTest {

    private UserRepository userRepository;
    private UserPreferenceRepository preferenceRepository;
    private NotificationLogRepository logRepository;

    private ChannelProvider emailProvider;
    private ChannelProvider smsProvider;
    private ChannelProvider pushProvider;
    private ChannelProvider inAppProvider;

    private NotificationService service;

    private User bob;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        preferenceRepository = mock(UserPreferenceRepository.class);
        logRepository = mock(NotificationLogRepository.class);

        emailProvider = mockProvider(Channel.EMAIL);
        smsProvider = mockProvider(Channel.SMS);
        pushProvider = mockProvider(Channel.PUSH);
        inAppProvider = mockProvider(Channel.IN_APP);

        service = new NotificationService(
                userRepository,
                preferenceRepository,
                logRepository,
                List.of(emailProvider, smsProvider, pushProvider, inAppProvider)
        );

        bob = new User(2L, "Bob Verma", "bob@example.com", null);
    }

    private ChannelProvider mockProvider(Channel channel) {
        ChannelProvider provider = mock(ChannelProvider.class);
        when(provider.supports()).thenReturn(channel);
        return provider;
    }

    @Test
    void skipsChannelUserHasOptedOutOf_evenWhenRequested() throws ChannelDeliveryException {
        // Bob has opted OUT of SMS
        UserPreference prefs = new UserPreference();
        prefs.setEmailOptIn(true);
        prefs.setSmsOptIn(false);
        prefs.setPushOptIn(true);
        prefs.setInAppOptIn(true);

        when(userRepository.findById(2L)).thenReturn(Optional.of(bob));
        when(preferenceRepository.findByUserId(2L)).thenReturn(Optional.of(prefs));

        NotificationRequest request = new NotificationRequest(
                2L, "Order Shipped", "Your order is on its way", Set.of(Channel.SMS, Channel.EMAIL));

        NotificationResponse response = service.process(request);

        ChannelResult smsResult = resultFor(response, Channel.SMS);
        ChannelResult emailResult = resultFor(response, Channel.EMAIL);

        assertEquals(NotificationStatus.SKIPPED_PREFERENCE, smsResult.getStatus());
        assertEquals(NotificationStatus.SUCCESS, emailResult.getStatus());

        // SMS provider must NEVER be invoked once the user has opted out
        verify(smsProvider, never()).send(any(), any(), any());
        // But email, which is opted in, must be dispatched
        verify(emailProvider, times(1)).send(eq(bob), eq("Order Shipped"), eq("Your order is on its way"));
    }

    @Test
    void dispatchesToAllOptedInChannelsRequested() throws ChannelDeliveryException {
        UserPreference prefs = new UserPreference();
        prefs.setEmailOptIn(true);
        prefs.setSmsOptIn(true);
        prefs.setPushOptIn(true);
        prefs.setInAppOptIn(true);

        when(userRepository.findById(2L)).thenReturn(Optional.of(bob));
        when(preferenceRepository.findByUserId(2L)).thenReturn(Optional.of(prefs));

        NotificationRequest request = new NotificationRequest(
                2L, "Reminder", "Meeting at 5pm", Set.of(Channel.EMAIL, Channel.PUSH, Channel.IN_APP));

        NotificationResponse response = service.process(request);

        assertEquals(3, response.getResults().size());
        assertTrue(response.getResults().stream().allMatch(r -> r.getStatus() == NotificationStatus.SUCCESS));

        verify(emailProvider, times(1)).send(any(), any(), any());
        verify(pushProvider, times(1)).send(any(), any(), any());
        verify(inAppProvider, times(1)).send(any(), any(), any());
        verify(smsProvider, never()).send(any(), any(), any());
    }

    @Test
    void recordsFailedStatusWhenProviderThrows() throws ChannelDeliveryException {
        UserPreference prefs = new UserPreference();
        prefs.setEmailOptIn(true);

        when(userRepository.findById(2L)).thenReturn(Optional.of(bob));
        when(preferenceRepository.findByUserId(2L)).thenReturn(Optional.of(prefs));
        doThrow(new ChannelDeliveryException("SMTP timeout")).when(emailProvider).send(any(), any(), any());

        NotificationRequest request = new NotificationRequest(
                2L, "Alert", "Something happened", Set.of(Channel.EMAIL));

        NotificationResponse response = service.process(request);

        ChannelResult result = resultFor(response, Channel.EMAIL);
        assertEquals(NotificationStatus.FAILED, result.getStatus());
        assertTrue(result.getDetail().contains("SMTP timeout"));
    }

    @Test
    void everyDispatchAttemptIsPersistedToAuditLog() throws ChannelDeliveryException {
        UserPreference prefs = new UserPreference();
        prefs.setEmailOptIn(true);
        prefs.setSmsOptIn(false);

        when(userRepository.findById(2L)).thenReturn(Optional.of(bob));
        when(preferenceRepository.findByUserId(2L)).thenReturn(Optional.of(prefs));

        NotificationRequest request = new NotificationRequest(
                2L, "Update", "New version available", Set.of(Channel.EMAIL, Channel.SMS));

        service.process(request);

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(logRepository, times(2)).save(captor.capture());

        List<NotificationLog> saved = captor.getAllValues();
        assertTrue(saved.stream().anyMatch(l -> l.getChannel() == Channel.EMAIL && l.getStatus() == NotificationStatus.SUCCESS));
        assertTrue(saved.stream().anyMatch(l -> l.getChannel() == Channel.SMS && l.getStatus() == NotificationStatus.SKIPPED_PREFERENCE));
        saved.forEach(l -> assertEquals(2L, l.getRecipientId()));
    }

    @Test
    void throwsWhenUserDoesNotExist() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        NotificationRequest request = new NotificationRequest(
                999L, "Hi", "Body", Set.of(Channel.EMAIL));

        assertThrows(ResourceNotFoundException.class, () -> service.process(request));
    }

    @Test
    void defaultsToOptedOutOnAllChannelsWhenNoPreferenceRowExists() throws ChannelDeliveryException {
        when(userRepository.findById(2L)).thenReturn(Optional.of(bob));
        when(preferenceRepository.findByUserId(2L)).thenReturn(Optional.empty());

        NotificationRequest request = new NotificationRequest(
                2L, "Hello", "World", Set.of(Channel.EMAIL, Channel.SMS));

        NotificationResponse response = service.process(request);

        assertTrue(response.getResults().stream()
                .allMatch(r -> r.getStatus() == NotificationStatus.SKIPPED_PREFERENCE));
        verify(emailProvider, never()).send(any(), any(), any());
        verify(smsProvider, never()).send(any(), any(), any());
    }

    private ChannelResult resultFor(NotificationResponse response, Channel channel) {
        return response.getResults().stream()
                .filter(r -> r.getChannel() == channel)
                .findFirst()
                .orElseThrow(() -> new AssertionError("No result for channel " + channel));
    }
}
