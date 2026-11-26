package com.devinhy.Buyad_Platform.security;

import com.devinhy.Buyad_Platform.model.AccountStatus;
import com.devinhy.Buyad_Platform.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService
        implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) {

        var user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found")
                );

        String authority = user.getRole() == null
                ? "ROLE_ONBOARDING"
                : "ROLE_" + user.getRole().name();

        boolean accountActive =
                user.getAccountStatus() ==
                        AccountStatus.ACTIVE;

        boolean accountNotSuspended =
                user.getAccountStatus() !=
                        AccountStatus.SUSPENDED;

        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getPassword(),
                accountActive && user.isEmailVerified(),
                true,
                true,
                accountNotSuspended,
                List.of(new SimpleGrantedAuthority(authority))
        );
    }
}
