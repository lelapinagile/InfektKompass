package com.salk.aris_backend.audit;

import org.springframework.modulith.ApplicationModule;

/**
 * The audit module uses Hibernate Envers for cross-cutting audit trail concerns.
 * It requires direct access to entity classes from other modules, which is why
 * it is declared as OPEN — a recognised pattern in Spring Modulith for
 * infrastructure modules that cannot be decoupled via public APIs.
 */
@ApplicationModule(displayName = "audit")
public class AuditModule {
}





