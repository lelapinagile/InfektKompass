package com.salk.aris_backend;

import de.elnarion.util.plantuml.generator.classdiagram.PlantUMLClassDiagramGenerator;
import de.elnarion.util.plantuml.generator.classdiagram.config.PlantUMLClassDiagramConfigBuilder;
import org.junit.jupiter.api.Test;
import java.io.File;
import java.nio.file.Files;
import java.util.List;

class DiagramGeneratorTest {

    @Test
    void generateClassDiagram() throws Exception {
        List<String> scanPackages = List.of("com.salk.aris_backend");

        var builder = new PlantUMLClassDiagramConfigBuilder(scanPackages);

        var config = builder
                .withHideMethods(false)
                .withHideFieldsParameter(false)       // Show fields (contains associations)
                .withUseShortClassNames(true)         // Easier to read
                .withRemoveMethods(false)
                .withJPAAnnotations(false)
                .build();

        PlantUMLClassDiagramGenerator generator = new PlantUMLClassDiagramGenerator(config);
        String pumlContent = generator.generateDiagramText();

        File output = new File("target/generated-docs/class-diagram.puml");
        output.getParentFile().mkdirs();
        Files.writeString(output.toPath(), pumlContent);

        System.out.println("UML generated successfully!");
    }

    @Test
    void generateModuleDiagrams() throws Exception {
        generateDiagramForPackage("com.salk.aris_backend.auth", "auth-diagram.puml");

        generateDiagramForPackage("com.salk.aris_backend.datamanagement", "datamanagement-diagram.puml");
        generateDiagramForPackage("com.salk.aris_backend.usermanagement", "usermanagement-diagram.puml");
        generateDiagramForPackage("com.salk.aris_backend.audit", "audit-diagram.puml");
        generateDiagramForPackage("com.salk.aris_backend.report", "report-diagram.puml");
        generateDiagramForPackage("com.salk.aris_backend.email", "report-email.puml");
        generateDiagramForPackage("com.salk.aris_backend.common", "common-diagram.puml");
    }

    void generateDiagramForPackage(String packageName, String fileName) throws Exception {
        var builder = new PlantUMLClassDiagramConfigBuilder(List.of(packageName));
        var config = builder
                .withHideMethods(false)
                .withUseShortClassNames(true)
                .build();

        PlantUMLClassDiagramGenerator generator = new PlantUMLClassDiagramGenerator(config);
        String pumlContent = generator.generateDiagramText();

        File output = new File("target/generated-docs/" + fileName);
        output.getParentFile().mkdirs();
        Files.writeString(output.toPath(), pumlContent);
    }
}