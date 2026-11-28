package com.swiftdispatch.auth.controller;

import com.swiftdispatch.auth.dto.AuthResponse;
import com.swiftdispatch.auth.dto.LoginRequest;
import com.swiftdispatch.auth.dto.RegisterRequest;
import com.swiftdispatch.auth.service.AuthService;
import com.swiftdispatch.auth.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;

    public AuthController(AuthService authService, JwtService jwtService) {
        this.authService = authService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** Lets clients (and other services) check a token and read who it belongs to. */
    @GetMapping("/validate")
    public Map<String, Object> validate(@RequestHeader("Authorization") String authorization) {
        if (!authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Bearer token required");
        }
        try {
            Claims claims = jwtService.parse(authorization.substring(7));
            return Map.of("valid", true, "username", claims.getSubject(), "role", claims.get("role", String.class));
        } catch (JwtException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired token");
        }
    }
}
