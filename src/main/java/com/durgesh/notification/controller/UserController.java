package com.durgesh.notification.controller;

import com.durgesh.notification.dto.PreferenceRequest;
import com.durgesh.notification.dto.UserRequest;
import com.durgesh.notification.entity.User;
import com.durgesh.notification.entity.UserPreference;
import com.durgesh.notification.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping
    public ResponseEntity<User> createUser(@Valid @RequestBody UserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(request));
    }

    @GetMapping
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/{id}")
    public ResponseEntity<User> getUser(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUser(id));
    }

    @GetMapping("/{id}/preferences")
    public ResponseEntity<UserPreference> getPreferences(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getPreference(id));
    }

    @PutMapping("/{id}/preferences")
    public ResponseEntity<UserPreference> updatePreferences(@PathVariable Long id,
                                                              @RequestBody PreferenceRequest request) {
        return ResponseEntity.ok(userService.updatePreference(id, request));
    }
}
