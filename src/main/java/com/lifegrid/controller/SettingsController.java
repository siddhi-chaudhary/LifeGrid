package com.lifegrid.controller;

import com.lifegrid.dto.AuthDtos;
import com.lifegrid.dto.SettingsDtos;
import com.lifegrid.security.LifeGridUserDetails;
import com.lifegrid.security.SessionLoginHelper;
import com.lifegrid.service.SettingsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final SettingsService settings;
    private final SessionLoginHelper sessions;

    public SettingsController(SettingsService settings, SessionLoginHelper sessions) {
        this.settings = settings;
        this.sessions = sessions;
    }

    @PutMapping("/profile")
    public AuthDtos.UserResponse profile(@AuthenticationPrincipal LifeGridUserDetails me,
                                         @Valid @RequestBody SettingsDtos.ProfileRequest request) {
        return settings.updateProfile(me.getId(), request);
    }

    @PutMapping("/preferences")
    public AuthDtos.UserResponse preferences(@AuthenticationPrincipal LifeGridUserDetails me,
                                             @Valid @RequestBody SettingsDtos.PreferencesRequest request) {
        return settings.updatePreferences(me.getId(), request);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void password(@AuthenticationPrincipal LifeGridUserDetails me,
                         @Valid @RequestBody SettingsDtos.PasswordChangeRequest request) {
        settings.changePassword(me.getId(), request);
    }

    @DeleteMapping("/account")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAccount(@AuthenticationPrincipal LifeGridUserDetails me,
                              @Valid @RequestBody SettingsDtos.DeleteAccountRequest request,
                              HttpServletRequest http, HttpServletResponse response) {
        settings.deleteAccount(me.getId(), request);
        sessions.signOut(http, response);
    }
}
