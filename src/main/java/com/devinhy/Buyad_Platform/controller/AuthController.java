
package com.devinhy.Buyad_Platform.controller;

import com.devinhy.Buyad_Platform.auth.dto.*;
import com.devinhy.Buyad_Platform.auth.dto.request.*;
import com.devinhy.Buyad_Platform.auth.dto.response.*;
import com.devinhy.Buyad_Platform.config.AuthCookieConfig;
import com.devinhy.Buyad_Platform.service.AuthService.AuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.web.csrf.CsrfToken;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
//    private final CsrfToken csrfToken;
    private final AuthService authService;
    private final AuthCookieConfig authCookieConfig;

    @GetMapping("/csrf")
    public ResponseEntity<String> csrf(CsrfToken csrfToken) {
        return ResponseEntity.ok(csrfToken.getToken());
    }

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
        return authenticatedResponse(
                authService.verifyEmail(request)
        );
    }

    // LOGIN
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        return authenticatedResponse(
                authService.login(request)
        );
    }

    // REFRESH TOKEN
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @CookieValue(
                    name = "buyad_refresh",
                    required = false
            ) String refreshToken
    ) {

        if (refreshToken == null || refreshToken.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token is missing"
            );
        }

        return authenticatedResponse(
                authService.refresh(refreshToken)
        );
    }

    // LOGOUT
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse> logout(
            @CookieValue(
                    name = "buyad_refresh",
                    required = false
            ) String refreshToken
    ) {

        ApiResponse response = authService.logout(refreshToken);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookieConfig.clearRefreshCookie().toString()
                )
                .body(response);
    }

    // AUTHENTICATED RESPONSE WITH HTTP-ONLY REFRESH COOKIE
    private ResponseEntity<AuthResponse> authenticatedResponse(
            AuthResponse response
    ) {

        String refreshToken = response.getRefreshToken();

        if (refreshToken == null || refreshToken.isBlank()) {
            throw new IllegalStateException(
                    "Refresh token was not generated"
            );
        }

        // Remove refresh token from the JSON response.
        response.setRefreshToken(null);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        authCookieConfig
                                .createRefreshCookie(refreshToken)
                                .toString()
                )
                .body(response);
    }
}
