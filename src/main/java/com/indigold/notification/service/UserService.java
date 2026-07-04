package com.indigold.notification.service;

import com.indigold.notification.dto.PreferenceRequest;
import com.indigold.notification.dto.UserRequest;
import com.indigold.notification.entity.User;
import com.indigold.notification.entity.UserPreference;
import com.indigold.notification.exception.ResourceNotFoundException;
import com.indigold.notification.repository.UserPreferenceRepository;
import com.indigold.notification.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserPreferenceRepository userPreferenceRepository;

    public User createUser(UserRequest request) {
        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .phoneNumber(request.getPhoneNumber())
                .build();
        user = userRepository.save(user);

        // Every new user gets a preference row, opted into everything by default.
        UserPreference preference = UserPreference.builder()
                .user(user)
                .emailEnabled(true)
                .smsEnabled(true)
                .pushEnabled(true)
                .inAppEnabled(true)
                .build();
        userPreferenceRepository.save(preference);

        return user;
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: id=" + id));
    }

    public UserPreference getPreference(Long userId) {
        return userPreferenceRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Preference not found for userId=" + userId));
    }

    public UserPreference updatePreference(Long userId, PreferenceRequest request) {
        UserPreference preference = getPreference(userId);
        preference.setEmailEnabled(request.isEmailEnabled());
        preference.setSmsEnabled(request.isSmsEnabled());
        preference.setPushEnabled(request.isPushEnabled());
        preference.setInAppEnabled(request.isInAppEnabled());
        return userPreferenceRepository.save(preference);
    }
}
