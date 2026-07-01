package com.indigold.notification.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.indigold.notification.entity.User;
import com.indigold.notification.entity.UserPreference;
import com.indigold.notification.repository.UserPreferenceRepository;
import com.indigold.notification.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;

/**
 * Full-stack slice test: real Spring context + in-memory H2, exercising the
 * endpoint exactly the way curl/Postman would, including bean validation
 * (missing fields -> 400) and a 404 for an unknown user.
 */
@SpringBootTest
@AutoConfigureMockMvc
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserPreferenceRepository preferenceRepository;

    private Long userId;

    @BeforeEach
    void setUp() {
        User user = userRepository.save(new User(null, "Test User " + System.nanoTime(), "test" + System.nanoTime() + "@example.com", null));
        UserPreference prefs = new UserPreference();
        prefs.setUser(user);
        prefs.setEmailOptIn(true);
        prefs.setSmsOptIn(false);
        prefs.setPushOptIn(true);
        prefs.setInAppOptIn(true);
        preferenceRepository.save(prefs);
        userId = user.getId();
    }

    @Test
    void returns400WhenRequiredFieldsMissing() throws Exception {
        Map<String, Object> badPayload = Map.of("title", "Missing userId and body");

        mockMvc.perform(post("/api/notifications")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badPayload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.userId").exists());
    }

    @Test
    void returns404ForUnknownUser() throws Exception {
        Map<String, Object> payload = Map.of(
                "userId", 999999,
                "title", "Hello",
                "body", "World",
                "channels", Set.of("EMAIL"));

        mockMvc.perform(post("/api/notifications")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isNotFound());
    }

    @Test
    void skipsOptedOutChannelAndDispatchesOptedInChannel() throws Exception {
        Map<String, Object> payload = Map.of(
                "userId", userId,
                "title", "Promo",
                "body", "50% off today",
                "channels", Set.of("EMAIL", "SMS"));

        mockMvc.perform(post("/api/notifications")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[?(@.channel=='SMS')].status").value("SKIPPED_PREFERENCE"))
                .andExpect(jsonPath("$.results[?(@.channel=='EMAIL')].status").value("SUCCESS"));

        // Audit trail should be queryable afterwards
        mockMvc.perform(get("/api/notifications/history/" + userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }
}
