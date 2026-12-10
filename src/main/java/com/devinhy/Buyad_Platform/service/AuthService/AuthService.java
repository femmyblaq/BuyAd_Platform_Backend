
package com.devinhy.Buyad_Platform.service.AuthService;

import com.devinhy.Buyad_Platform.auth.dto.CompleteProfileRequest;
import com.devinhy.Buyad_Platform.auth.dto.LoginRequest;
import com.devinhy.Buyad_Platform.auth.dto.SelectRoleRequest;
import com.devinhy.Buyad_Platform.auth.dto.request.*;
import com.devinhy.Buyad_Platform.auth.dto.response.*;
import com.devinhy.Buyad_Platform.model.*;
import com.devinhy.Buyad_Platform.repository.*;
import com.devinhy.Buyad_Platform.security.*;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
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
    private final JavaMailSender mailSender;

    @Value("${app.jwt.refresh-expiration}")
    private long refreshExpiration;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    // -----------------------------------------
    // 1. REGISTER
    // -----------------------------------------

    @Transactional
    public AuthResponse register(RegisterRequest request) {

        String email = request.getEmail().trim().toLowerCase();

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

        String onboardingToken =
                jwtService.generateOnboardingToken(user);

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
    public ApiResponse selectRole(
            String email,
            SelectRoleRequest request
    ) {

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

        return new ApiResponse(
                true,
                "Account role selected successfully"
        );
    }

    // -----------------------------------------
    // 3. COMPLETE PROFILE
    // -----------------------------------------

//    @Transactional
//    public ApiResponse completeProfile(
//            String email,
//            CompleteProfileRequest request
//    ) {
//
//        User user = getUser(email);
//
//        if (user.getAccountStatus() != AccountStatus.PENDING_PROFILE) {
//            throw new ResponseStatusException(
//                    HttpStatus.BAD_REQUEST,
//                    "Profile completion is not available"
//            );
//        }
//
//        user.setCountry(request.getCountry().trim());
//        user.setOrganisationType(
//                request.getOrganisationType().trim()
//        );
//
//        user.setWebsite(
//                request.getWebsite() == null
//                        ? null
//                        : request.getWebsite().trim()
//        );
//
//        user.setOnboardingCompleted(true);
//        user.setAccountStatus(
//                AccountStatus.PENDING_VERIFICATION
//        );
//
//        userRepository.save(user);
//
//        sendVerificationEmail(user);
//
//        return new ApiResponse(
//                true,
//                "Profile completed. Please verify your email."
//        );
//    }
@Transactional
public ApiResponse completeProfile(
        String email,
        CompleteProfileRequest request
) {

    System.out.println("[PROFILE] Starting profile completion");

    User user = getUser(email);

    System.out.println("[PROFILE] User found: " + user.getEmail());

    if (user.getAccountStatus() != AccountStatus.PENDING_PROFILE) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Profile completion is not available"
        );
    }

    user.setCountry(request.getCountry().trim());

    user.setOrganisationType(
            request.getOrganisationType().trim()
    );

    user.setWebsite(
            request.getWebsite() == null
                    ? null
                    : request.getWebsite().trim()
    );

    user.setOnboardingCompleted(true);

    user.setAccountStatus(
            AccountStatus.PENDING_VERIFICATION
    );

    System.out.println("[PROFILE] Saving user");

    userRepository.save(user);

    System.out.println("[PROFILE] User saved. Generating verification email");

    sendVerificationEmail(user);

    System.out.println("[PROFILE] Verification email sent successfully");

    return new ApiResponse(
            true,
            "Profile completed. Please verify your email."
    );
}

    // -----------------------------------------
    // 4. EMAIL VERIFICATION
    // -----------------------------------------

    @Transactional
    public AuthResponse verifyEmail(
            VerifyEmailRequest request
    ) {

        String hash = tokenUtil.hashToken(request.getToken());

        EmailVerificationToken verification =
                verificationRepository.findByTokenHash(hash)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Invalid verification token"
                                )
                        );

        if (verification.isUsed()
                || verification.getExpiresAt().isBefore(
                LocalDateTime.now()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Verification token has expired or has already been used"
            );
        }

        User user = verification.getUser();

        if (user.getAccountStatus() !=
                AccountStatus.PENDING_VERIFICATION) {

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

        String email = request.getEmail()
                .trim()
                .toLowerCase();

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        email,
                        request.getPassword()
                )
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
                .expiresAt(
                        LocalDateTime.now().plusSeconds(
                                refreshExpiration / 1000
                        )
                )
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

        RefreshToken storedToken =
                refreshTokenRepository.findByTokenHashForUpdate(hash)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.UNAUTHORIZED,
                                        "Invalid refresh token"
                                )
                        );



        if (storedToken.isRevoked()
                || storedToken.getExpiresAt().isBefore(
                LocalDateTime.now()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token expired or revoked"
            );
        }

        User user = storedToken.getUser();

        if (user.getAccountStatus() != AccountStatus.ACTIVE
                || !user.isEmailVerified()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Account is not active"
            );
        }

        // Rotate the old refresh token.
        storedToken.setRevoked(true);
        refreshTokenRepository.save(storedToken);

        return createAuthenticatedSession(user);
    }


    @Transactional
    public ApiResponse resendVerification(String email) {
        userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .filter(u -> u.getAccountStatus() == AccountStatus.PENDING_VERIFICATION)
                .ifPresent(this::sendVerificationEmail);

        // Same response either way, so it doesn't reveal which emails exist.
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

        refreshTokenRepository
                .findByTokenHashForUpdate(hash)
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

        return userRepository.findByEmail(
                email.toLowerCase()
        ).orElseThrow(() ->
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                )
        );
    }

    private void sendVerificationEmail(User user) {

        // Invalidate any previously issued verification token.
        verificationRepository.deleteByUserId(user.getId());

        String rawToken = tokenUtil.generateToken();

        EmailVerificationToken verification =
                EmailVerificationToken.builder()
                        .tokenHash(tokenUtil.hashToken(rawToken))
                        .user(user)
                        .expiresAt(LocalDateTime.now().plusMinutes(30))
                        .used(false)
                        .build();

        verificationRepository.save(verification);

        String encodedToken = URLEncoder.encode(
                rawToken,
                StandardCharsets.UTF_8
        );

        String verificationUrl =
                frontendUrl.replaceAll("/+$", "")
                        + "/verify-email?token=" + encodedToken;

        try {
            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(user.getEmail());
            helper.setSubject("Verify your BuyAd account");
            helper.setText(
                            "<div style='background:#F3F5F7;padding:40px 16px;font-family:Arial,sans-serif;'>"
                                    + "<div style='max-width:520px;margin:auto;background:#FFFFFF;"
                                    + "border:1px solid #E4E7EC;border-radius:14px;padding:40px 32px;'>"

                                    + "<h1 style='color:#111827;font-size:28px;margin:0 0 24px;'>BuyAd</h1>"

                                    + "<h2 style='color:#111827;font-size:22px;'>Welcome to BuyAd!</h2>"

                                    + "<p style='color:#344054;line-height:1.7;'>Hello "
                                    + escapeHtml(user.getFullName()) + ",</p>"

                                    + "<p style='color:#667085;line-height:1.7;'>"
                                    + "Thank you for joining BuyAd. Please verify your email address "
                                    + "to activate your account and access your advertising marketplace."
                                    + "</p>"

                                    + "<div style='margin:30px 0;'>"
                                    + "<a href='" + verificationUrl + "' "
                                    + "style='display:inline-block;background:#10B981;color:#FFFFFF;"
                                    + "padding:14px 26px;text-decoration:none;border-radius:8px;"
                                    + "font-weight:bold;'>Verify My Email</a>"
                                    + "</div>"

                                    + "<p style='color:#667085;font-size:13px;line-height:1.6;'>"
                                    + "This verification link expires in 30 minutes. "
                                    + "If you did not create a BuyAd account, you can ignore this email."
                                    + "</p>"

                                    + "<hr style='border:none;border-top:1px solid #E4E7EC;margin:28px 0;'/>"

                                    + "<p style='color:#98A2B3;font-size:12px;'>"
                                    + "BuyAd Limited | Africa's Leading Global DOOH MediaX"
                                    + "</p>"

                                    + "</div></div>",
                            true
                    );

            mailSender.send(message);

        } catch (MessagingException exception) {
            throw new IllegalStateException(
                    "Unable to send verification email",
                    exception
            );
        }
    }

    private String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
