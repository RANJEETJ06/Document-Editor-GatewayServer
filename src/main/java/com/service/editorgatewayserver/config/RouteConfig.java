package com.service.editorgatewayserver.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RouteConfig {

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("user-service", r -> r.path("/api/users/**")
                        .uri("http://localhost:8000"))
                .route("document-service", r -> r.path("/api/documents/**")
                        .uri("http://localhost:9000"))
                .route("document-service", r -> r.path("/ws/**")
                        .uri("http://localhost:9000"))
                .route("communication-service", r -> r.path("/api/chat/**")
                        .uri("http://localhost:9080"))
                .route("communication-service", r -> r.path("/chat/**")
                        .uri("http://localhost:9080"))
                .route("login", r -> r.path("/login/**", "/oauth2/**")
                        .filters(f -> f)
                        .uri("no://op"))
                .build();
    }
}
