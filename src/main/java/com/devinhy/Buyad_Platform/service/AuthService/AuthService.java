package com.devinhy.Buyad_Platform.service.AuthService;

import com.devinhy.Buyad_Platform.auth.dto.CompleteProfileRequest;
import com.devinhy.Buyad_Platform.auth.dto.LoginRequest;
import com.devinhy.Buyad_Platform.auth.dto.SelectRoleRequest;
import com.devinhy.Buyad_Platform.auth.dto.request.*;
import com.devinhy.Buyad_Platform.auth.dto.response.*;
import com.devinhy.Buyad_Platform.model.*;
import com.devinhy.Buyad_Platform.repository.*;
import com.devinhy.Buyad_Platform.security.*;
import com.devinhy.Buyad_Platform.service.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final EmailVerificationTokenRepository verificationRepository;

    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenUtil tokenUtil;
    private final AuthenticationManager authenticationManager;
    private final EmailService emailService;

    @Value("${app.jwt.refresh-expiration}")
    private long refreshExpiration;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    // -----------------------------------------
    // 1. REGISTER
    // -----------------------------------------

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        if (!request.isTermsAccepted()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You must accept the terms and conditions"
            );
        }

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Passwords do not match"
            );
        }

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists"
            );
        }

        User user = User.builder()
                .username(email)
                .email(email)
                .fullName(request.getFullName().trim())
                .companyName(request.getCompanyName().trim())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(null)
                .accountStatus(AccountStatus.PENDING_ROLE)
                .emailVerified(false)
                .onboardingCompleted(false)
                .build();

        userRepository.save(user);

        String onboardingToken = jwtService.generateOnboardingToken(user);

        return AuthResponse.builder()
                .message("Account created. Select your account role.")
                .accessToken(onboardingToken)
                .tokenType("Bearer")
                .expiresIn(jwtService.getOnboardingExpiration())
                .email(user.getEmail())
                .accountStatus(user.getAccountStatus().name())
                .onboardingCompleted(false)
                .build();
    }

    // -----------------------------------------
    // 2. SELECT ROLE
    // -----------------------------------------

    @Transactional
    public ApiResponse selectRole(String email, SelectRoleRequest request) {
        User user = getUser(email);

        if (user.getAccountStatus() != AccountStatus.PENDING_ROLE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Role selection is not available for this account"
            );
        }

        if (request.getRole() == Role.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Administrator role cannot be self-assigned"
            );
        }

        user.setRole(request.getRole());
        user.setAccountStatus(AccountStatus.PENDING_PROFILE);
        userRepository.save(user);

        return new ApiResponse(true, "Account role selected successfully");
    }

    // -----------------------------------------
    // 3. COMPLETE PROFILE
    // -----------------------------------------

    @Transactional
    public ApiResponse completeProfile(String email, CompleteProfileRequest request) {
        User user = getUser(email);

        if (user.getAccountStatus() != AccountStatus.PENDING_PROFILE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Profile completion is not available"
            );
        }

        user.setCountry(request.getCountry().trim());
        user.setOrganisationType(request.getOrganisationType().trim());
        user.setWebsite(
                request.getWebsite() == null ? null : request.getWebsite().trim()
        );
        user.setOnboardingCompleted(true);
        user.setAccountStatus(AccountStatus.PENDING_VERIFICATION);

        userRepository.save(user);
        sendVerificationEmail(user);

        return new ApiResponse(true, "Profile completed. Please verify your email.");
    }

    // -----------------------------------------
    // 4. EMAIL VERIFICATION
    // -----------------------------------------

    @Transactional
    public AuthResponse verifyEmail(VerifyEmailRequest request) {
        String hash = tokenUtil.hashToken(request.getToken());

        EmailVerificationToken verification = verificationRepository.findByTokenHash(hash)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid verification token"
                ));

        if (verification.isUsed() || verification.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Verification token has expired or has already been used"
            );
        }

        User user = verification.getUser();

        if (user.getAccountStatus() != AccountStatus.PENDING_VERIFICATION) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Account is not awaiting email verification"
            );
        }

        verification.setUsed(true);
        user.setEmailVerified(true);
        user.setAccountStatus(AccountStatus.ACTIVE);

        verificationRepository.save(verification);
        userRepository.save(user);

        return createAuthenticatedSession(user);
    }

    // -----------------------------------------
    // 5. LOGIN
    // -----------------------------------------

    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.getPassword())
        );

        User user = getUser(email);

        if (!user.isEmailVerified()
                || user.getAccountStatus() != AccountStatus.ACTIVE
                || !user.isOnboardingCompleted()
                || user.getRole() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Please complete your registration and verify your email"
            );
        }

        return createAuthenticatedSession(user);
    }

    // -----------------------------------------
    // 6. CREATE AUTHENTICATED SESSION
    // -----------------------------------------

    private AuthResponse createAuthenticatedSession(User user) {
        if (user.getRole() == null
                || user.getAccountStatus() != AccountStatus.ACTIVE
                || !user.isEmailVerified()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Account is not eligible for authentication"
            );
        }

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = tokenUtil.generateToken();

        RefreshToken storedToken = RefreshToken.builder()
                .tokenHash(tokenUtil.hashToken(refreshToken))
                .user(user)
                .expiresAt(LocalDateTime.now().plusSeconds(refreshExpiration / 1000))
                .revoked(false)
                .build();

        refreshTokenRepository.save(storedToken);

        return AuthResponse.builder()
                .message("Authentication successful")
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtService.getAccessExpiration())
                .email(user.getEmail())
                .role(user.getRole().name())
                .accountStatus(user.getAccountStatus().name())
                .onboardingCompleted(user.isOnboardingCompleted())
                .build();
    }

    // -----------------------------------------
    // 7. REFRESH TOKEN
    // -----------------------------------------

    @Transactional
    public AuthResponse refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token is required"
            );
        }

        String hash = tokenUtil.hashToken(refreshToken);

        RefreshToken storedToken = refreshTokenRepository.findByTokenHashForUpdate(hash)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid refresh token"
                ));

        if (storedToken.isRevoked() || storedToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token expired or revoked"
            );
        }

        User user = storedToken.getUser();

        if (user.getAccountStatus() != AccountStatus.ACTIVE || !user.isEmailVerified()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Account is not active"
            );
        }

        storedToken.setRevoked(true);
        refreshTokenRepository.save(storedToken);

        return createAuthenticatedSession(user);
    }

    @Transactional
    public ApiResponse resendVerification(String email) {
        userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .filter(u -> u.getAccountStatus() == AccountStatus.PENDING_VERIFICATION)
                .ifPresent(this::sendVerificationEmail);

        return new ApiResponse(true, "If this account is awaiting verification, a new email has been sent.");
    }

    // -----------------------------------------
    // 8. LOGOUT
    // -----------------------------------------

    @Transactional
    public ApiResponse logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return new ApiResponse(true, "Logged out successfully");
        }

        String hash = tokenUtil.hashToken(refreshToken);

        refreshTokenRepository.findByTokenHashForUpdate(hash)
                .ifPresent(token -> {
                    if (!token.isRevoked()) {
                        token.setRevoked(true);
                        refreshTokenRepository.save(token);
                    }
                });

        return new ApiResponse(true, "Logged out successfully");
    }

    // -----------------------------------------
    // 9. HELPER METHODS
    // -----------------------------------------

    private User getUser(String email) {
        return userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));
    }

    private void sendVerificationEmail(User user) {
        verificationRepository.deleteByUserId(user.getId());

        String rawToken = tokenUtil.generateToken();

        EmailVerificationToken verification = EmailVerificationToken.builder()
                .tokenHash(tokenUtil.hashToken(rawToken))
                .user(user)
                .expiresAt(LocalDateTime.now().plusMinutes(30))
                .used(false)
                .build();

        verificationRepository.save(verification);

        emailService.sendVerificationEmail(user.getEmail(), rawToken);
    }
}