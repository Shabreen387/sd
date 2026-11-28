package com.swiftdispatch.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(min = 3, max = 50) @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "letters, digits, . _ - only")
        String username,
        @NotBlank @Size(min = 6, max = 100) String password,
        @NotBlank String fullName,
        @NotBlank @Email String email,
        String phone) {
}
