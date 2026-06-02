package com.salk.aris_backend;


import org.junit.jupiter.api.Test;

import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

class ModulithDocumentationTests {

    ApplicationModules modules = ApplicationModules.of(ArisBackendApplication.class);

    @Test
    void createModulithDocumentation() {
        new Documenter(modules)
                .writeModulesAsPlantUml()
                .writeDocumentation();
    }
}