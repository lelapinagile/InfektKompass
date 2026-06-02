package com.salk.aris_backend;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.core.VerificationOptions;

class ModuleBoundaryTests {

    private static final ApplicationModules modules = ApplicationModules.of(ArisBackendApplication.class);

    @Test
    void verifyModuleStructureAndDependencies() {
        modules.verify();
    }

    @Test
    void verifyAllModulesExist() {
        assert modules.getModuleByName("auth").isPresent()           : "auth module not found";
        assert modules.getModuleByName("usermanagement").isPresent() : "usermanagement module not found";
        assert modules.getModuleByName("email").isPresent()          : "email module not found";
        assert modules.getModuleByName("datamanagement").isPresent() : "datamanagement module not found";
        assert modules.getModuleByName("report").isPresent()         : "report module not found";
        assert modules.getModuleByName("audit").isPresent()          : "audit module not found";
        assert modules.getModuleByName("common").isPresent()         : "common module not found";
    }

    @Test
    void verifyModuleCount() {
        long moduleCount = modules.stream().count();
        assert moduleCount >= 7 : "Expected at least 7 modules, but found " + moduleCount;
    }

    @Test
    void displayModuleArchitecture() {
        System.out.println("\n=== Module Architecture ===");
        modules.stream().forEach(module ->
                System.out.println("  " + module.getDisplayName()));
    }
}
