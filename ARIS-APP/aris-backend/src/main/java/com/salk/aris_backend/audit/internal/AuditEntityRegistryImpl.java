package com.salk.aris_backend.audit.internal;

import com.salk.aris_backend.audit.api.AuditEntityRegistry;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
class AuditEntityRegistryImpl implements AuditEntityRegistry {

    private final Map<String, Class<?>> registry = new ConcurrentHashMap<>();

    @Override
    public void register(String path, Class<?> entityClass) {
        registry.put(path, entityClass);
    }

    @Override
    public Map<String, Class<?>> getRegisteredEntities() {
        return Collections.unmodifiableMap(registry);
    }
}

