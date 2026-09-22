package com.entitykart.monolith.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.url:http://localhost:9001}")
    private String appUrl;

    @Value("${app.cors.allowed-origins:http://localhost:9001,http://localhost:3000}")
    private String allowedOrigins;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        java.util.Set<String> patternSet = new java.util.LinkedHashSet<>();
        if (allowedOrigins != null && !allowedOrigins.isBlank()) {
            for (String o : allowedOrigins.split(",")) {
                String trimmed = o.trim();
                if (!trimmed.isEmpty()) patternSet.add(trimmed);
            }
        }
        // Always permit local loopback & mobile gateway ports
        patternSet.add("http://127.0.0.1:*");
        patternSet.add("http://localhost:*");
        patternSet.add("http://10.0.2.2:*");
        patternSet.add("http://*.local:*");

        String[] patterns = patternSet.toArray(String[]::new);

        registry.addMapping("/**")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("X-Request-Id", "Content-Disposition", "Content-Type", "Content-Length", "Authorization")
                .allowCredentials(true)
                .allowedOriginPatterns(patterns);
    }

    @Override
    public void addResourceHandlers(org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/", "file:frontend/dist/frontend-app/browser/")
                .resourceChain(true);
    }

    // ── SPA Forward Controller ────────────────────────────────────────────────
    // Catch-all for SPA deep links (e.g. /login without the #!)
    // If a route isn't found (404), forward it to index.html so AngularJS handles it.
    @Controller
    static class SpaForwardController implements org.springframework.boot.web.servlet.error.ErrorController {

        @GetMapping({
            "/login", "/register", "/products", "/products/**", "/product/**",
            "/cart", "/checkout", "/orders", "/profile", "/wishlist", "/returns", "/admin", "/admin/**"
        })
        public String forwardSpaRoutes() {
            return "forward:/index.html";
        }

        @org.springframework.web.bind.annotation.RequestMapping("/error")
        public String handleError(jakarta.servlet.http.HttpServletRequest request) {
            Object status = request.getAttribute(jakarta.servlet.RequestDispatcher.ERROR_STATUS_CODE);
            if (status != null && Integer.valueOf(status.toString()) == 404) {
                return "forward:/index.html";
            }
            return "forward:/index.html";
        }
    }
}

