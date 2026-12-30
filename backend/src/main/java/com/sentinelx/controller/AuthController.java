package com.sentinelx.controller;

import com.sentinelx.dto.AuthDtos.*;
import com.sentinelx.service.AuthService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
public class AuthController {
    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }

    @GetMapping("/config")
    public AuthConfig config() {
        return service.config();
    }

    @PostMapping("/google")
    public LoginResponse google(@Valid @RequestBody GoogleLoginRequest request) {
        return service.googleLogin(request);
    }

    @GetMapping("/me")
    public UserResponse me() {
        return service.me();
    }
}
