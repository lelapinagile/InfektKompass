package com.salk.aris_backend.monitoring.internal;

import io.prometheus.metrics.instrumentation.jvm.JvmMetrics;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;

@Configuration
class MonitoringConfiguration {

    @PostConstruct
    void registerJvmMetrics() {
        JvmMetrics.builder().register();
    }
}
