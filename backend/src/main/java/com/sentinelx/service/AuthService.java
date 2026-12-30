package com.sentinelx.service;

import com.sentinelx.dto.AuthDtos.*;
import com.sentinelx.entity.User;
import com.sentinelx.exception.ApiException;
import com.sentinelx.mapper.Mapper;
import com.sentinelx.repository.UserRepository;
import com.sentinelx.security.CurrentUser;
import com.sentinelx.security.GoogleTokenVerifier;
import com.sentinelx.security.JwtService;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final AuditService audit;
    private final GoogleTokenVerifier google;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt, AuditService audit,
            GoogleTokenVerifier google) {
        this.google = google;
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.audit = audit;
    }

    public LoginResponse login(LoginRequest request) {
        User user = users.findByUsername(request.username())
                .filter(User::isEnabled)
                .filter(u -> encoder.matches(request.password(), u.getPasswordHash()))
                .orElse(null);
        if (user == null) {
            audit.record(request.username(), "LOGIN_FAILED", "USER", request.username(), "Invalid credentials");
            throw new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS", "Invalid username or password");
        }
        return signedIn(user, null);
    }

    public AuthConfig config() {
        return new AuthConfig(google.enabled() ? google.clientId() : null);
    }

    /** Signs in an already authorised user; a Google account on its own grants nothing. */
    public LoginResponse googleLogin(GoogleLoginRequest request) {
        if (!google.enabled()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "GOOGLE_SIGN_IN_DISABLED", "Google sign-in is not configured");
        }
        GoogleTokenVerifier.Identity identity;
        try {
            identity = google.verify(request.credential());
        } catch (JwtException e) {
            audit.record("google-sign-in", "LOGIN_FAILED", "USER", "google", "Invalid Google token");
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_GOOGLE_TOKEN", "Google sign-in failed");
        }
        User user = users.findByGoogleSubject(identity.subject())
                // First use: match the address an admin linked. A bound user only matches its own Google id.
                .or(() -> users.findByEmail(identity.email()).filter(u -> u.getGoogleSubject() == null))
                .filter(User::isEnabled)
                .orElse(null);
        if (user == null) {
            audit.record(identity.email(), "LOGIN_FAILED", "USER", identity.email(), "Google account not authorised");
            throw new ApiException(HttpStatus.FORBIDDEN, "GOOGLE_ACCOUNT_NOT_AUTHORISED",
                    "This Google account is not authorised. Ask an administrator to link it to a user.");
        }
        if (user.getGoogleSubject() == null) {
            user.setGoogleSubject(identity.subject());
            users.save(user);
        }
        return signedIn(user, "google");
    }

    private LoginResponse signedIn(User user, String method) {
        JwtService.Token token = jwt.issue(user);
        audit.record(user.getUsername(), "LOGIN_SUCCEEDED", "USER", user.getUsername(), method);
        return new LoginResponse(token.value(), token.expiresAt(), Mapper.user(user));
    }

    private String availableEmail(String email) {
        if (email == null || email.isBlank()) return null;
        String normalised = email.trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(normalised)) {
            throw ApiException.conflict("EMAIL_TAKEN", "That email is already linked to a user");
        }
        return normalised;
    }

    public UserResponse me() {
        return users.findByUsername(CurrentUser.username()).map(Mapper::user)
                .orElseThrow(() -> ApiException.notFound("User", CurrentUser.username()));
    }

    public List<UserResponse> list() {
        return users.findAll(Sort.by("id")).stream().map(Mapper::user).toList();
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        if (users.existsByUsername(request.username())) {
            throw ApiException.conflict("USERNAME_TAKEN", "Username already exists");
        }
        User user = new User();
        user.setUsername(request.username());
        user.setFullName(request.fullName());
        user.setPasswordHash(encoder.encode(request.password()));
        user.setRole(request.role());
        user.setEmail(availableEmail(request.email()));
        user.setCreatedAt(Instant.now());
        users.save(user);
        audit.record("USER_CREATED", "USER", user.getUsername(), "role=" + user.getRole());
        return Mapper.user(user);
    }

    @Transactional
    public UserResponse update(Long id, UpdateUserRequest request) {
        User user = require(id);
        if (isSelf(user) && (!request.enabled() || request.role() != user.getRole())) {
            throw ApiException.rule("SELF_MODIFICATION", "You cannot disable yourself or change your own role");
        }
        user.setFullName(request.fullName());
        user.setRole(request.role());
        user.setEnabled(request.enabled());
        // Omitted means unchanged; blank removes the link. A new address must be bound afresh.
        if (request.email() != null && !request.email().trim().equalsIgnoreCase(String.valueOf(user.getEmail()))) {
            user.setEmail(availableEmail(request.email()));
            user.setGoogleSubject(null);
            audit.record("USER_GOOGLE_LINK_CHANGED", "USER", user.getUsername(), user.getEmail());
        }
        audit.record("USER_UPDATED", "USER", user.getUsername(),
                "role=" + user.getRole() + " enabled=" + user.isEnabled());
        return Mapper.user(user);
    }

    /** Users are deactivated rather than removed so that history keeps a valid actor. */
    @Transactional
    public void deactivate(Long id) {
        User user = require(id);
        if (isSelf(user)) throw ApiException.rule("SELF_MODIFICATION", "You cannot delete your own account");
        user.setEnabled(false);
        audit.record("USER_DEACTIVATED", "USER", user.getUsername(), null);
    }

    private User require(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User", String.valueOf(id)));
    }

    private static boolean isSelf(User user) {
        return user.getUsername().equals(CurrentUser.username());
    }
}
