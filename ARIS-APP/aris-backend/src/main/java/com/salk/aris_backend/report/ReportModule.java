package com.salk.aris_backend.report;

import org.springframework.modulith.ApplicationModule;

@ApplicationModule(
    displayName = "report",
    allowedDependencies = {"datamanagement::api", "datamanagement::request", "datamanagement::response", "usermanagement::api", "common"})
public class ReportModule {
}
