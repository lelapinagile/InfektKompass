package com.salk.aris_backend.authentication.internal.security;

import com.salk.aris_backend.authentication.internal.service.RestPersistentTokenRememberMeServices;
import com.salk.aris_backend.usermanagement.api.UserAPI;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.FormLoginConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.RememberMeServices;
import org.springframework.security.web.authentication.rememberme.PersistentTokenRepository;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.ForwardedHeaderFilter;

import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {

    private final AuthenticationUserDetailsService userDetailsService;
    private final CookieCsrfTokenRepository csrfTokenRepository;
    private final MfaAuthorizationManager mfaAuthorizationManager;
    private static final Logger logger = LoggerFactory.getLogger(SecurityConfiguration.class);

    @Value("${frontend.origin:http://localhost:3000}")
    private String frontendOrigin;

    @Value("${security.remember-me-key}")
    private String rememberMeKey;

    public SecurityConfiguration(AuthenticationUserDetailsService userDetailsService,
                                  CookieCsrfTokenRepository csrfTokenRepository,
                                  MfaAuthorizationManager mfaAuthorizationManager) {
        this.userDetailsService = userDetailsService;
        this.csrfTokenRepository = csrfTokenRepository;
        this.mfaAuthorizationManager = mfaAuthorizationManager;
    }

    @Bean
    @Order(0)
    SecurityFilterChain actuatorSecurityChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/actuator/**")
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/prometheus", "/actuator/health").permitAll()
                        .anyRequest().authenticated()
                )
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, authEx) -> {
                            logger.warn("Actuator request blocked: {} {}", req.getMethod(), req.getRequestURI());
                            res.sendError(401);
                        })
                );
        return http.build();
    }

    @Bean
    @Order(1)
    SecurityFilterChain webSecurityChain(HttpSecurity http, PersistentTokenRepository tokenRepository, UserAPI userAPI) throws Exception {
        http
                .securityMatcher("/api/**")
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                )
                .securityContext(context -> context
                        .securityContextRepository(securityContextRepository())
                )
                .addFilterBefore(new MustChangePasswordFilter(), AuthorizationFilter.class)
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/api/auth/csrf").permitAll()
                        .requestMatchers("/api/auth/login").permitAll()
                        .requestMatchers("/api/auth/magic-login").permitAll()
                        // MFA endpoints only need FACTOR_PASSWORD – users complete or set up
                        // their second factor here before gaining full access
                        .requestMatchers("/api/auth/mfa/**").authenticated()
                        .requestMatchers("/api/auth/logout").authenticated()
                        .requestMatchers("/api/auth/change-password").authenticated()
                        .requestMatchers("/api/auth/me/**").authenticated()
                        .requestMatchers("/api/auth/me/permissions").authenticated()
                        // All other API endpoints: MfaAuthorizationManager enforces the
                        // second factor when mfa.required=true
                        .requestMatchers("/api/**").access(mfaAuthorizationManager)
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .maximumSessions(-1)
                        .sessionRegistry(sessionRegistry())
                        .expiredSessionStrategy(event -> {
                            event.getResponse().setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            event.getResponse().setContentType("application/json");
                            event.getResponse().getWriter().print("{\"error\": \"Session expired\"}");
                        })
                )
                .rememberMe(remember -> remember
                        .rememberMeServices(rememberMeServices(userDetailsService, tokenRepository, userAPI))
                )
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, authEx) -> {
                            logger.warn("Request blocked by authSecurityChain: {} {}", req.getMethod(), req.getRequestURI());
                            res.sendError(401);
                        })
                );

        return http.build();
    }

    @Bean
    SecurityFilterChain defaultSecurityChain(HttpSecurity http) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(FormLoginConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs",
                                "/v3/api-docs/**"
                        ).authenticated()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().denyAll())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, authEx) -> {
                            logger.warn("Request blocked by defaultSecurityChain: {} {}", req.getMethod(), req.getRequestURI());
                            res.sendError(401);
                        })
                );
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(frontendOrigin));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of(
                "Authorization",
                "Content-Type",
                "X-XSRF-TOKEN"
        ));
        config.setAllowCredentials(true);
        config.setExposedHeaders(List.of("X-XSRF-TOKEN"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder);
        return authProvider;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    ForwardedHeaderFilter forwardedHeaderFilter() {
        return new ForwardedHeaderFilter();
    }

    @Bean
    FilterRegistrationBean<ForwardedHeaderFilter> forwardedHeaderFilterRegistration(
            ForwardedHeaderFilter filter) {
        FilterRegistrationBean<ForwardedHeaderFilter> bean =
                new FilterRegistrationBean<>(filter);
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return bean;
    }

    @Bean
    public RememberMeServices rememberMeServices(UserDetailsService userDetailsService,
                                                  PersistentTokenRepository tokenRepository,
                                                  UserAPI userAPI) {
        RestPersistentTokenRememberMeServices services = new RestPersistentTokenRememberMeServices(
                rememberMeKey,
                userDetailsService,
                tokenRepository,
                userAPI);
        services.setParameter("rememberMe");
        services.setTokenValiditySeconds(60 * 60 * 24 * 14);
        return services;
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }
}
