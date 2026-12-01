package com.lifegrid.service;

import com.lifegrid.dto.AuthDtos;
import com.lifegrid.dto.SettingsDtos;
import com.lifegrid.entity.User;
import com.lifegrid.exception.BadRequestException;
import com.lifegrid.exception.ResourceNotFoundException;
import com.lifegrid.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SettingsService {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public SettingsService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional
    public AuthDtos.UserResponse updateProfile(Long userId, SettingsDtos.ProfileRequest request) {
        User user = load(userId);
        user.setName(request.name().trim());
        return AuthDtos.UserResponse.from(user);
    }

    @Transactional
    public AuthDtos.UserResponse updatePreferences(Long userId, SettingsDtos.PreferencesRequest request) {
        User user = load(userId);
        if (request.theme() != null) user.setTheme(request.theme());
        if (request.currency() != null) user.setCurrency(request.currency());
        return AuthDtos.UserResponse.from(user);
    }

    @Transactional
    public void changePassword(Long userId, SettingsDtos.PasswordChangeRequest request) {
        User user = load(userId);
        if (!encoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Your current password is not correct");
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw new BadRequestException("Choose a password different from the current one");
        }
        user.setPasswordHash(encoder.encode(request.newPassword()));
    }

    /** Deletes the account; all owned rows are removed by the database foreign keys (ON DELETE CASCADE). */
    @Transactional
    public void deleteAccount(Long userId, SettingsDtos.DeleteAccountRequest request) {
        User user = load(userId);
        if (!encoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadRequestException("That password is not correct");
        }
        users.delete(user);
    }

    private User load(Long userId) {
        return users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User"));
    }
}
