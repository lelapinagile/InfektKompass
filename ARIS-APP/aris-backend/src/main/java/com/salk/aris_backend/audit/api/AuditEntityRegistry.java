package com.salk.aris_backend.audit.api;

import java.util.Map;

/**
 * Public API for registering auditable entities with the audit module.
 * Each module registers its own entities — the audit module itself does
 * not need to know about any internal types from other modules.
 */
public interface AuditEntityRegistry {
    void register(String path, Class<?> entityClass);
    Map<String, Class<?>> getRegisteredEntities();
}

