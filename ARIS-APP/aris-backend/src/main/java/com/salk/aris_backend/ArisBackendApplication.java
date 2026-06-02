package com.salk.aris_backend;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.modulith.ApplicationModule;
import org.springframework.modulith.ApplicationModuleInitializer;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;


@SpringBootApplication
@ConfigurationPropertiesScan
public class ArisBackendApplication {

	private static Logger logger = LoggerFactory.getLogger(ArisBackendApplication.class);
	public static void main(String[] args) {
		logger.info("Starting Application");
		SpringApplication.run(ArisBackendApplication.class, args);
		logger.info("Application Started");
	}

}
