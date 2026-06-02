package com.salk.aris_backend.report.internal.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.servlet.config.annotation.AsyncSupportConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AsyncConfig implements WebMvcConfigurer {

    @Override
    public void configureAsyncSupport(AsyncSupportConfigurer configurer) {
        configurer.setTaskExecutor(reportTaskExecutor());
        // Set a global timeout for PDF generation (e.g., 60 seconds)
        configurer.setDefaultTimeout(60_000);
    }

    @Bean(name = "reportTaskExecutor")
    public ThreadPoolTaskExecutor reportTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        // Only allow 2-4 concurrent PDF generations to protect RAM
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);

        // If 4 reports are running, 10 more can wait in line
        executor.setQueueCapacity(10);

        executor.setThreadNamePrefix("PdfGen-");
        executor.initialize();
        return executor;
    }
}