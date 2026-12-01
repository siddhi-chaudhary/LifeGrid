package com.lifegrid.dto;

import com.lifegrid.validation.StrongPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class SettingsDtos {
    private SettingsDtos() {}

    public record ProfileRequest(@NotBlank(message = "Name is required") @Size(max = 100) String name) {}

    public record PreferencesRequest(
            @Pattern(regexp = "light|dark", message = "Theme must be light or dark") String theme,
            @Pattern(regexp = "INR|USD|EUR|GBP", message = "Unsupported currency") String currency) {}

    public record PasswordChangeRequest(
            @NotBlank(message = "Enter your current password") String currentPassword,
            @NotBlank(message = "Enter a new password") @StrongPassword String newPassword) {}

    public record DeleteAccountRequest(@NotBlank(message = "Enter your password to confirm") String password) {}
}
