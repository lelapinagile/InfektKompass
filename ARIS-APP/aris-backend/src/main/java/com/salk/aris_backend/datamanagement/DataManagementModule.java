package com.salk.aris_backend.datamanagement;

import org.springframework.modulith.ApplicationModule;

@ApplicationModule(
        allowedDependencies = {"audit::api", "common"})
public class DataManagementModule {
}
