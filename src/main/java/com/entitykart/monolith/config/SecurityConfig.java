
package com.entitykart.monolith.config;

import com.entitykart.monolith.security.JwtAuthenticationFilter;

import lombok.RequiredArgsConstructor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())

                .authorizeHttpRequests(auth -> auth

                        // 1. Static frontend resources
                        .requestMatchers(
                                "/",
                                "/index.html",
                                "/favicon.*",
                                "/*.js",
                                "/*.css",
                                "/images/**",
                                "/static/**"
                        ).permitAll()

                        // 2. Actuator health endpoints
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/info"
                        ).permitAll()

                        // 3. Public authentication endpoints
                        .requestMatchers(
                                "/api/auth/**",
                                "/api/users/login",
                                "/api/users/register",
                                "/api/users/refresh-token",
                                "/api/users/forgot-password",
                                "/api/users/reset-password"
                        ).permitAll()

                        // 4. Public catalog endpoints
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/products/**",
                                "/api/categories/**",
                                "/api/subcategories/**",
                                "/api/reviews/**",
                                "/api/pincodes/**"
                        ).permitAll()

                        .requestMatchers("/graphql/**").permitAll()

                        // 5. Payment webhooks
                        .requestMatchers(
                                "/api/payments/razorpay/webhook",
                                "/api/payments/webhook"
                        ).permitAll()

                        // 6. Admin-only endpoints
                        // Wishlist /all must remain before /api/wishlist/**
                        .requestMatchers(
                                "/api/admin/**",
                                "/api/users/all",
                                "/api/users/stats",
                                "/api/payments/all",
                                "/api/wishlist/all"
                        ).hasRole("ADMIN")

                        // 7. Authenticated customer operations
                        .requestMatchers(
                                "/api/cart/**",
                                "/api/orders/**",
                                "/api/payments/**",
                                "/api/wishlist/**",
                                "/api/returns/**",
                                "/api/users/me"
                        ).authenticated()

                        // 8. Existing fallback policy
                        .anyRequest().permitAll()
                )

                .addFilterBefore(
                        jwtAuthFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}
