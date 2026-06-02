package com.salk.aris_backend.authentication.internal.security;

import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.usermanagement.api.UserSecurityDetailsDTO;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class AuthenticationUserDetails implements UserDetails {

    private final UserSecurityDetailsDTO userSecurityDetails;

    public AuthenticationUserDetails(UserSecurityDetailsDTO userSecurityDetails) {
        this.userSecurityDetails = userSecurityDetails;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<GrantedAuthority> list;

        if (Boolean.TRUE.equals(userSecurityDetails.isRootAdmin())) {
            // Root admin implicitly holds every defined authority
            list = Arrays.stream(AuthorityDefinitions.Authorities.values())
                    .map(a -> (GrantedAuthority) new SimpleGrantedAuthority(a.name()))
                    .collect(Collectors.toList());
        } else {
            var perms = Optional.ofNullable(userSecurityDetails.permissions())
                    .orElse(java.util.Collections.emptySet());
            list = perms.stream()
                    .map(p -> (GrantedAuthority) new SimpleGrantedAuthority(p))
                    .collect(Collectors.toList());
        }

        list.add(new SimpleGrantedAuthority("ROLE_USER"));
        return list;
    }

    @Override
    public String getPassword() {
        return userSecurityDetails.pwdhash();
    }

    @Override
    public String getUsername() {
        return userSecurityDetails.email();
    }

    @Override
    public boolean isEnabled() {
        return userSecurityDetails.isEnabled();
    }

    public UserSecurityDetailsDTO getUserSecurityDetails() {
        return userSecurityDetails;
    }
}
