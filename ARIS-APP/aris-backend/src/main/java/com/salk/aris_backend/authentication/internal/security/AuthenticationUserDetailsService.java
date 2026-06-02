package com.salk.aris_backend.authentication.internal.security;

import com.salk.aris_backend.usermanagement.api.UserAPI;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationUserDetailsService implements UserDetailsService {

    private final UserAPI userLookupService;

    public AuthenticationUserDetailsService(UserAPI userLookupService) {
        this.userLookupService = userLookupService;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        var userDetailsDTO = userLookupService.getUserSecurityDetailsByEmail(email);

        if (userDetailsDTO.isEmpty()) {
            throw new UsernameNotFoundException("User not found with email: " + email);
        }

        return new AuthenticationUserDetails(userDetailsDTO.get());
    }



}
