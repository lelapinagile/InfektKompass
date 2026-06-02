package com.salk.aris_backend.report.internal.service;

import com.salk.aris_backend.report.internal.dto.ReportEntityType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
class ReportPermissionChecker {

    void checkEntityPermissions(List<ReportEntityType> entityTypes) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Set<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        List<String> denied = entityTypes.stream()
                .map(ReportEntityType::requiredAuthority)
                .distinct()
                .filter(authority -> !authorities.contains(authority))
                .collect(Collectors.toList());

        if (!denied.isEmpty()) {
            throw new AccessDeniedException(
                    "Missing permissions to include requested entity types in report: " + String.join(", ", denied)
            );
        }
    }
}
