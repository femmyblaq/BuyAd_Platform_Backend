
package com.devinhy.Buyad_Platform.security;

import com.devinhy.Buyad_Platform.model.AccountStatus;
import com.devinhy.Buyad_Platform.model.User;
import com.devinhy.Buyad_Platform.repository.UserRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;


    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {

        String path = request.getServletPath();

        return path.equals("/api/v1/auth/register")
                || path.equals("/api/v1/auth/login")
                || path.equals("/api/v1/auth/refresh")
                || path.equals("/api/v1/auth/verify-email")
                || path.equals("/api/v1/auth/logout")
                || path.equals("/api/v1/auth/csrf");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        // Continue if no Bearer token is provided.
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(7);

        try {

            // 1. Extract JWT claims.
            var claims = jwtService.extractAllClaims(token);

            String email = claims.getSubject();
            String tokenType = claims.get("tokenType", String.class);

            if (email == null || tokenType == null) {
                filterChain.doFilter(request, response);
                return;
            }

            // 2. Identify the requested endpoint.
            String path = request.getServletPath();

            boolean onboardingEndpoint =
                    path.equals("/api/v1/auth/select-role")
                            || path.equals("/api/v1/auth/complete-profile");

            boolean accessEndpoint =
                    path.startsWith("/api/v1/")
                            && !path.startsWith("/api/v1/auth/");

            // Also allow access tokens on normal authenticated auth routes
            // only if you explicitly add those routes here later.
            String expectedType = onboardingEndpoint
                    ? "ONBOARDING"
                    : "ACCESS";

            // 3. Retrieve the user from the database.
            Optional<User> optionalUser =
                    userRepository.findByEmail(email);

            if (optionalUser.isEmpty()) {
                filterChain.doFilter(request, response);
                return;
            }

            User user = optionalUser.get();

            // 4. Validate account status for the relevant token type.
            boolean validAccountStatus;

            if ("ONBOARDING".equals(tokenType)) {

                validAccountStatus =
                        user.getAccountStatus() == AccountStatus.PENDING_ROLE
                                || user.getAccountStatus() == AccountStatus.PENDING_PROFILE;

            } else {

                validAccountStatus =
                        user.getAccountStatus() == AccountStatus.ACTIVE
                                && user.isEmailVerified()
                                && user.isOnboardingCompleted()
                                && user.getRole() != null;
            }

            // 5. Validate token type, account status and JWT.
            if (onboardingEndpoint || accessEndpoint) {

                if (expectedType.equals(tokenType)
                        && validAccountStatus
                        && jwtService.isTokenValid(
                        token,
                        user,
                        expectedType
                ))  {

                    String authority = "ONBOARDING".equals(tokenType)
                            ? "ROLE_ONBOARDING"
                            : "ROLE_" + user.getRole().name();

                    // 6. Create Spring Security authentication.
                    var authentication =
                            new UsernamePasswordAuthenticationToken(
                                    email,
                                    null,
                                    List.of(
                                            new SimpleGrantedAuthority(authority)
                                    )
                            );

                    authentication.setDetails(
                            new WebAuthenticationDetailsSource()
                                    .buildDetails(request)
                    );

                    SecurityContextHolder.getContext()
                            .setAuthentication(authentication);
                }
            }

        } catch (JwtException | IllegalArgumentException exception) {

            // Invalid or expired token.
            SecurityContextHolder.clearContext();
        }

        // 7. Continue the filter chain.
        filterChain.doFilter(request, response);
    }


}
