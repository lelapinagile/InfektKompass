package com.salk.aris_backend.authentication;

import org.springframework.modulith.ApplicationModule;

@ApplicationModule(
        allowedDependencies = {"usermanagement::api", "email::email", "common"})
public class AuthenticationModule {
}
