package com.lifegrid.dto;

import com.lifegrid.entity.User;
import com.lifegrid.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Please enter your name") @Size(max = 100) String name,
            @NotBlank(message = "Please enter your email") @Email(message = "Enter a valid email") @Size(max = 150) String email,
            @NotBlank(message = "Please choose a password") @StrongPassword String password) {}

    public record LoginRequest(
            @NotBlank(message = "Please enter your email") String email,
            @NotBlank(message = "Please enter your password") String password) {}

    public record UserResponse(Long id, String name, String email, String theme, String currency, LocalDateTime createdAt) {
        public static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getTheme(), u.getCurrency(), u.getCreatedAt());
        }
    }
}
