package com.sentinelx.controller;

import com.sentinelx.dto.AuthDtos.*;
import com.sentinelx.service.AuthService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "User management")
public class UserController {
    private final AuthService service;

    public UserController(AuthService service) {
        this.service = service;
    }

    @GetMapping
    public List<UserResponse> list() {
        return service.list();
    }

    /** Names usable as investigation assignees; visible to everyone who can assign. */
    @GetMapping("/assignees")
    @PreAuthorize("hasAnyRole('ADMIN','FRAUD_ANALYST','INVESTIGATOR')")
    public List<String> assignees() {
        return service.list().stream()
                .filter(u -> u.enabled() && (u.role().name().equals("INVESTIGATOR") || u.role().name().equals("ADMIN")))
                .map(UserResponse::username).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.deactivate(id);
    }
}
