package com.sentinelx.security;

import com.sentinelx.repository.UserRepository;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class JwtAuthFilter extends OncePerRequestFilter {
    static final String ERROR_ATTRIBUTE = "sentinelx.auth.error";

    private final JwtService jwt;
    private final UserRepository users;

    public JwtAuthFilter(JwtService jwt, UserRepository users) {
        this.jwt = jwt;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                // Role is read from the database so disabling or demoting a user takes effect immediately.
                users.findByUsername(jwt.username(header.substring(7)))
                        .filter(u -> u.isEnabled())
                        .ifPresentOrElse(u -> SecurityContextHolder.getContext().setAuthentication(
                                        new UsernamePasswordAuthenticationToken(u.getUsername(), null,
                                                List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name())))),
                                () -> request.setAttribute(ERROR_ATTRIBUTE, "INVALID_TOKEN"));
            } catch (ExpiredJwtException e) {
                request.setAttribute(ERROR_ATTRIBUTE, "TOKEN_EXPIRED");
            } catch (JwtException | IllegalArgumentException e) {
                request.setAttribute(ERROR_ATTRIBUTE, "INVALID_TOKEN");
            }
        }
        chain.doFilter(request, response);
    }
}
