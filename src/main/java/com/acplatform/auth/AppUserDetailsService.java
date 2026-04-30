package com.acplatform.auth;

import com.acplatform.user.AppUserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads an {@link com.acplatform.user.AppUser} by email for the standard
 * Spring Security username/password flow used at login. Email lookup is
 * case-insensitive to match the unique constraint semantics expected by
 * users.
 */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final AppUserRepository users;

    public AppUserDetailsService(AppUserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return users.findByEmailIgnoreCase(email)
            .map(CustomUserDetails::new)
            .orElseThrow(() -> new UsernameNotFoundException("No user with email " + email));
    }
}
