package com.lifegrid.controller;

import com.lifegrid.dto.AuthDtos;
import com.lifegrid.entity.User;
import com.lifegrid.security.LifeGridUserDetails;
import com.lifegrid.security.SessionLoginHelper;
import com.lifegrid.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthenticationManager authenticationManager;
    private final SessionLoginHelper sessions;

    public AuthController(AuthService authService, AuthenticationManager authenticationManager, SessionLoginHelper sessions) {
        this.authService = authService;
        this.authenticationManager = authenticationManager;
        this.sessions = sessions;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthDtos.UserResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest request,
                                                          HttpServletRequest http, HttpServletResponse response) {
        User user = authService.register(request);
        LifeGridUserDetails details = new LifeGridUserDetails(user);
        Authentication auth = UsernamePasswordAuthenticationToken.authenticated(details, null, details.getAuthorities());
        sessions.signIn(auth, http, response);
        return ResponseEntity.status(HttpStatus.CREATED).body(AuthDtos.UserResponse.from(user));
    }

    @PostMapping("/login")
    public AuthDtos.UserResponse login(@Valid @RequestBody AuthDtos.LoginRequest request,
                                       HttpServletRequest http, HttpServletResponse response) {
        Authentication auth = authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                request.email().trim().toLowerCase(Locale.ROOT), request.password()));
        sessions.signIn(auth, http, response);
        return authService.me(((LifeGridUserDetails) auth.getPrincipal()).getId());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest http, HttpServletResponse response) {
        sessions.signOut(http, response);
    }

    @GetMapping("/me")
    public AuthDtos.UserResponse me(@AuthenticationPrincipal LifeGridUserDetails me) {
        return authService.me(me.getId());
    }
}
