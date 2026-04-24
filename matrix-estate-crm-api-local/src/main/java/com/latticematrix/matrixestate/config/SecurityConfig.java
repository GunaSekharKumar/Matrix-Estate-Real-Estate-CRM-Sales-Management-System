package com.latticematrix.matrixestate.config;

import com.latticematrix.matrixestate.config.security.jwt.JwtAuthFilter;
import com.latticematrix.matrixestate.config.security.jwt.JwtEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableMethodSecurity
@EnableCaching
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final JwtEntryPoint jwtEntryPoint;
    private final UserDetailsService userDetailsService;

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public FilterRegistrationBean<JwtAuthFilter> jwtAuthFilterRegistration(JwtAuthFilter filter) {
        FilterRegistrationBean<JwtAuthFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(jwtEntryPoint))
                .authenticationProvider(authenticationProvider())

                .authorizeHttpRequests(auth -> auth
                        // 1. PUBLIC ENDPOINTS (Added Forgot Password Config Here)
                        .requestMatchers(
                                "/api/auth/login",
                                "/api/auth/register-super-admin",
                                "/api/auth/forgot-password", // <--- Public
                                "/api/auth/verify-otp",      // <--- Public
                                "/api/auth/reset-password",  // <--- Public
                                "/error"
                        ).permitAll()

                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // 2. Super Admin Only
                        .requestMatchers("/api/auth/register-admin").hasAuthority("SUPER_ADMIN")
                        .requestMatchers("/api/companies/**").hasAuthority("SUPER_ADMIN")

                        // 3. Property Types
                        .requestMatchers(HttpMethod.GET, "/api/property-types/**").authenticated()
                        .requestMatchers("/api/property-types/**").hasAuthority("SUPER_ADMIN")

                        // 4. Properties
                        .requestMatchers(HttpMethod.GET, "/api/properties/**")
                        .hasAnyAuthority("SUPER_ADMIN", "ADMIN", "MANAGER", "ASSOCIATE")
                        .requestMatchers("/api/properties/**").hasAnyAuthority("SUPER_ADMIN", "ADMIN", "MANAGER")

                        // 5. Units & Approvals
                        .requestMatchers("/api/units/**").hasAnyAuthority("SUPER_ADMIN", "ADMIN", "MANAGER", "ASSOCIATE")
                        .requestMatchers("/api/approvals/**").hasAnyAuthority("SUPER_ADMIN", "ADMIN", "MANAGER")

                        // 6. Leads
                        .requestMatchers("/api/leads/**").hasAnyAuthority("SUPER_ADMIN", "ADMIN", "MANAGER", "ASSOCIATE")

                        // 7. Stats
                        .requestMatchers("/api/stats/**").hasAnyAuthority("SUPER_ADMIN", "ADMIN", "MANAGER")

                        .requestMatchers("/api/users/**").hasAnyAuthority("SUPER_ADMIN", "ADMIN", "MANAGER")

                        // 8. Catch-all
                        .requestMatchers(HttpMethod.GET, "/api/**").authenticated()

                        .requestMatchers("/api/v1/s3/**").authenticated()
                        .anyRequest().authenticated()
                );

        http.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        // Ensure your frontend URL is listed here
        config.setAllowedOrigins(List.of("http://localhost:5173", "http://localhost:3000", "http://192.168.1.32:5173","https://sfh6vdcn-5173.inc1.devtunnels.ms"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}