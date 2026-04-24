package com.latticematrix.matrixestate.config.security.service;

import com.latticematrix.matrixestate.entity.Role;
import com.latticematrix.matrixestate.entity.User;
import com.latticematrix.matrixestate.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Service to load user-specific data during authentication.
 * Updated for Email-Only Login.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    /**
     * Locates the user based on the email address.
     * @param email The email address identifying the user.
     */
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        log.info("Loading user for authentication | email={}", email);
        String cleanEmail = email != null ? email.trim() : "";

        // [CHANGED] STRICTLY EMAIL LOOKUP
        // We no longer check 'findByUsername' because that field is gone.
        User user = userRepository.findByEmail(cleanEmail)
                .orElseThrow(() -> {
                    log.error("Authentication failed | Email not found: {}", cleanEmail);
                    return new UsernameNotFoundException("User not found with email: " + cleanEmail);
                });

        boolean enabled = user.isEnabled();
        boolean accountNonLocked = !user.isLocked();

        log.info("Auth user found | email={} | enabled={} | locked={} | roles={}",
                user.getEmail(),
                enabled,
                user.isLocked(),
                user.getRoles().stream().map(Role::getName).toList()
        );

        // Return Spring Security User object
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail()) // Use Email as the unique principal
                .password(user.getPassword())
                .authorities(user.getRoles().stream()
                        .map(Role::getName) // Ensure ROLE_ prefix if not in DB
                        .toArray(String[]::new))
                .disabled(!enabled)
                .accountLocked(!accountNonLocked)
                .build();
    }

    @CacheEvict(value = "usersCache", key = "#email")
    public void clearUserCache(String email) {
        log.info("Cleared cache for user: {}", email);
    }
}