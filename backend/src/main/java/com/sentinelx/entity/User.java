package com.sentinelx.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "users") @Getter @Setter
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String username;
    private String fullName;
    private String passwordHash;
    /** Pre-authorised Google address, lower case. */
    private String email;
    /** Google account id, bound at the first Google sign-in. */
    private String googleSubject;
    @Enumerated(EnumType.STRING)
    private Role role;
    private boolean enabled = true;
    private Instant createdAt;
}
