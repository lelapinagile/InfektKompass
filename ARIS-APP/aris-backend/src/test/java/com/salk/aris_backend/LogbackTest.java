package com.salk.aris_backend;

import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LogbackTest {
    private static final Logger logger = LoggerFactory.getLogger(LogbackTest.class);

    @Test
    public void testLogback() {
        logger.info("This is an INFO level message from LogbackTest.");
        logger.warn("This is a WARN level message from LogbackTest.");
        logger.error("This is an ERROR level message from LogbackTest.");
    }

    @Test
    public void testInfoLogging() {
        logger.info("Application started successfully");
        logger.info("Processing user request with ID: {}", 12345);
    }

    @Test
    public void testWarnLogging() {
        logger.warn("Deprecated method used");
        logger.warn("Resource pool is running low: {} of {} available", 5, 100);
    }

    @Test
    public void testErrorLogging() {
        logger.error("Database connection failed");
        try {
            throw new RuntimeException("Test exception for logging");
        } catch (RuntimeException e) {
            logger.error("An error occurred while processing request", e);
        }
    }
}


