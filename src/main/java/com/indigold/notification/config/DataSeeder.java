package com.indigold.notification.config;

import com.indigold.notification.entity.User;
import com.indigold.notification.entity.UserPreference;
import com.indigold.notification.repository.UserPreferenceRepository;
import com.indigold.notification.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds a couple of demo users on startup so the API is immediately
 * testable via curl/Postman without a separate "create user" step (the
 * assignment scopes user creation out - it only asks for a preferences
 * schema). Only runs against an empty DB, so it's safe to leave in place
 * even if a real user-registration flow is added later.
 */
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final UserPreferenceRepository preferenceRepository;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        User alice = new User(null, "Alice Sharma", "alice@example.com", null);
        alice = userRepository.save(alice);
        UserPreference aliceOptIn = new UserPreference();
        aliceOptIn.setUser(alice);
        aliceOptIn.setEmailOptIn(true);
        aliceOptIn.setSmsOptIn(true);
        aliceOptIn.setPushOptIn(true);
        aliceOptIn.setInAppOptIn(true);
        preferenceRepository.save(aliceOptIn);

        User bob = new User(null, "Bob Verma", "bob@example.com", null);
        bob = userRepository.save(bob);
        UserPreference bobPrefs = new UserPreference();
        bobPrefs.setUser(bob);
        bobPrefs.setEmailOptIn(true);
        bobPrefs.setSmsOptIn(false); // Bob has opted OUT of SMS - use this to test the skip logic
        bobPrefs.setPushOptIn(true);
        bobPrefs.setInAppOptIn(false);
        preferenceRepository.save(bobPrefs);

        System.out.println("Seeded demo users: id=1 Alice (all channels ON), id=2 Bob (SMS & IN_APP OFF)");
    }
}
