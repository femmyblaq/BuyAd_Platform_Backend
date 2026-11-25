package com.devinhy.Buyad_Platform.controller;
import com.devinhy.Buyad_Platform.auth.dto.*;
import com.devinhy.Buyad_Platform.auth.dto.request.RegisterRequest;
import com.devinhy.Buyad_Platform.model.User;
import com.devinhy.Buyad_Platform.repository.UserRepository;
import com.devinhy.Buyad_Platform.service.AuthService.AuthService;
import jakarta.mail.MessagingException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.devinhy.Buyad_Platform.auth.dto.request.*;
import com.devinhy.Buyad_Platform.auth.dto.response.*;
import com.devinhy.Buyad_Platform.service.AuthService.AuthService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // REGISTER
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(authService.register(request));
    }

    // SELECT ROLE
    @PostMapping("/select-role")
    public ResponseEntity<ApiResponse> selectRole(
            @Valid @RequestBody SelectRoleRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                authService.selectRole(
                        authentication.getName(),
                        request
                )
        );
    }

    // COMPLETE PROFILE
    @PostMapping("/complete-profile")
    public ResponseEntity<ApiResponse> completeProfile(
            @Valid @RequestBody CompleteProfileRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                authService.completeProfile(
                        authentication.getName(),
                        request
                )
        );
    }

    // VERIFY EMAIL
    @PostMapping("/verify-email")
    public ResponseEntity<AuthResponse> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request
    ) {
        return ResponseEntity.ok(
                authService.verifyEmail(request)
        );
    }

    // LOGIN
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        return ResponseEntity.ok(
                authService.login(request)
        );
    }

    // REFRESH TOKEN
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @RequestBody RefreshTokenRequest request
    ) {
        return ResponseEntity.ok(
                authService.refresh(request.getRefreshToken())
        );
    }

    // LOGOUT
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse> logout(
            @RequestBody RefreshTokenRequest request
    ) {
        return ResponseEntity.ok(
                authService.logout(request.getRefreshToken())
        );
    }
}

