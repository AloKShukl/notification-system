package com.indigold.notification.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Per-user opt-in flags, one boolean per channel. A dedicated table (rather
 * than columns bolted onto User) keeps the preference concern separate and
 * makes it trivial to add a 5th channel later.
 */
@Entity
@Table(name = "user_preferences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    // user_id also serves as the PK here (shared primary key via @MapsId)
    @Column(name = "user_id", insertable = false, updatable = false)
    private Long userId;

    @Column(nullable = false)
    private boolean emailOptIn = true;

    @Column(nullable = false)
    private boolean smsOptIn = true;

    @Column(nullable = false)
    private boolean pushOptIn = true;

    @Column(nullable = false)
    private boolean inAppOptIn = true;

    /**
     * Central lookup used by the routing engine: "has this user opted into
     * channel X?" Keeps the enum-to-boolean mapping in one place instead of
     * a switch statement scattered across the service layer.
     */
    public boolean isOptedIn(Channel channel) {
        return switch (channel) {
            case EMAIL -> emailOptIn;
            case SMS -> smsOptIn;
            case PUSH -> pushOptIn;
            case IN_APP -> inAppOptIn;
        };
    }
}
