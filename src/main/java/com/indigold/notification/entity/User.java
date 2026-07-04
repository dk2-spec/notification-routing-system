package com.indigold.notification.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

/**
 * Basic user profile.
 *
 * Relationship notes (owner side is marked explicitly since this is a common
 * point of confusion in JPA):
 *  - User -> UserPreference is One-to-One. UserPreference is the OWNER (it
 *    holds the @JoinColumn "user_id"). User holds the inverse side via
 *    mappedBy, so no extra column is added to the users table.
 *  - User -> NotificationHistory is One-to-Many. NotificationHistory is
 *    always the owner of a Many-to-One/One-to-Many pair (it holds the FK).
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(length = 20)
    private String phoneNumber;

    // Inverse side of the 1:1 relationship - UserPreference owns the FK.
    @JsonIgnore
    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private UserPreference preference;
}
