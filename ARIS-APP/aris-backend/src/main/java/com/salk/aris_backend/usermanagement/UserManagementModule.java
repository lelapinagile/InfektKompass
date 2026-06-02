package com.salk.aris_backend.usermanagement;

import org.springframework.modulith.ApplicationModule;

@ApplicationModule(
        allowedDependencies = {"auth::auth", "audit::api", "common"})
public class UserManagementModule {
}
