package com.devinhy.Buyad_Platform.config;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class AuthCookieConfig {

    @Getter
    @Value("${app.auth.refresh-cookie-name:buyad_refresh}")
    private String cookieName;

    @Value("${app.auth.refresh-cookie-secure:false}")
    private boolean secure;

    @Value("${app.auth.refresh-cookie-same-site:Lax}")
    private String sameSite;

    @Value("${app.auth.refresh-cookie-path:/api/v1/auth}")
    private String path;

    @Value("${app.auth.refresh-expiration:2592000000}")
    private long refreshExpiration;

    public ResponseCookie createRefreshCookie(String token) {
        return ResponseCookie.from(cookieName, token)
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path(path)
                .maxAge(Duration.ofMillis(refreshExpiration))
                .build();
    }

    public ResponseCookie clearRefreshCookie() {
        return ResponseCookie.from(cookieName, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path(path)
                .maxAge(Duration.ZERO)
                .build();
    }
}
