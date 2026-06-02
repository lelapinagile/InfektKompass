package com.salk.aris_backend.monitoring.internal;

import io.prometheus.metrics.expositionformats.ExpositionFormats;
import io.prometheus.metrics.model.registry.PrometheusRegistry;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.boot.actuate.endpoint.web.annotation.WebEndpoint;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Component
@WebEndpoint(id = "prometheus")
class PrometheusMetricsEndpoint {

    @ReadOperation(produces = {
            "application/openmetrics-text;version=1.0.0;charset=utf-8",
            "text/plain;version=0.0.4;charset=utf-8",
            "text/plain"
    })
    public byte[] scrape() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ExpositionFormats.init()
                .getOpenMetricsTextFormatWriter()
                .write(baos, PrometheusRegistry.defaultRegistry.scrape());
        return baos.toByteArray();
    }
}
