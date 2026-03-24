package com.library.security;

import com.library.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Standalone UserDetailsService implementation.
 *
 * Extracted from SecurityConfig into its own @Service bean to break the
 * circular dependency:
 *   JwtFilter → UserDetailsService → SecurityConfig → JwtFilter
 *
 * Now the dependency graph is clean:
 *   JwtFilter           → UserDetailsServiceImpl → UserRepository
 *   SecurityConfig      → UserDetailsServiceImpl → UserRepository
 *   (no cycle)
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return userRepository.findByUsername(username)
                .map(user -> User.builder()
                        .username(user.getUsername())
                        .password(user.getPassword())
                        .roles(user.getRole().replace("ROLE_", ""))
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }
}