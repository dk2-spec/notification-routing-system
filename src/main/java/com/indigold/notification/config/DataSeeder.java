package com.indigold.notification.config;

import com.indigold.notification.entity.User;
import com.indigold.notification.entity.UserPreference;
import com.indigold.notification.repository.UserPreferenceRepository;
import com.indigold.notification.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds two demo users on startup so the endpoints can be exercised
 * immediately without a separate setup step.
 *
 * user 1 (alice)  - opted into everything
 * user 2 (bob)    - opted OUT of SMS, to demonstrate preference enforcement
 */
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final UserPreferenceRepository userPreferenceRepository;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        User alice = userRepository.save(User.builder()
                .username("alice")
                .email("alice@example.com")
                .phoneNumber("+15550001111")
                .build());
        userPreferenceRepository.save(UserPreference.builder()
                .user(alice)
                .emailEnabled(true)
                .smsEnabled(true)
                .pushEnabled(true)
                .inAppEnabled(true)
                .build());

        User bob = userRepository.save(User.builder()
                .username("bob")
                .email("bob@example.com")
                .phoneNumber("+15550002222")
                .build());
        userPreferenceRepository.save(UserPreference.builder()
                .user(bob)
                .emailEnabled(true)
                .smsEnabled(false)   // bob opted out of SMS
                .pushEnabled(true)
                .inAppEnabled(true)
                .build());
    }
}
