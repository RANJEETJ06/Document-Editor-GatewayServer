package com.service.editorgatewayserver.filters;

import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Order(-1) // High precedence
@Component
public class GlobalUserFilter implements GlobalFilter {

    private final WebClient webClient;

    public GlobalUserFilter(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.baseUrl("http://localhost:8000").build(); // User service base URL
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return exchange.getPrincipal()
                .filter(principal -> principal instanceof OAuth2AuthenticationToken)
                .cast(OAuth2AuthenticationToken.class)
                .map(OAuth2AuthenticationToken::getPrincipal)
                .cast(OAuth2User.class)
                .flatMap(oauth2User -> {
                    String email = oauth2User.getAttribute("email");
                    String name = oauth2User.getAttribute("name");
                    String sub = oauth2User.getAttribute("sub");

                    // Debug log
                    System.out.println("[GlobalUserFilter] OAuth2 User: " + email + ", " + name + ", " + sub);

                    // Ensure user exists in user-service (POST /api/users)
                    return webClient.post()
                            .uri("/api/users")
                            .header("X-User-Email", email != null ? email : "")
                            .header("X-User-Name", name != null ? name : "")
                            .header("X-User-GoogleSub", sub != null ? sub : "")
                            .retrieve()
                            .bodyToMono(Object.class) // replace Object.class with UserResponse if you have one
                            .doOnNext(user -> System.out.println("[GlobalUserFilter] User ensured: " + user))
                            .doOnError(err -> System.err.println("[GlobalUserFilter] User creation failed: " + err.getMessage()))
                            .onErrorResume(err -> Mono.empty())
                            .defaultIfEmpty(new Object())
                            .flatMap(user -> {
                                // Mutate headers for downstream services
                                ServerWebExchange mutatedExchange = exchange.mutate()
                                        .request(builder -> builder
                                                .headers(httpHeaders -> {
                                                    httpHeaders.set("X-User-Email", email != null ? email : "");
                                                    httpHeaders.set("X-User-Name", name != null ? name : "");
                                                    httpHeaders.set("X-User-GoogleSub", sub != null ? sub : "");
                                                })
                                                // Force POST only for /upload endpoints
                                                .method(exchange.getRequest().getURI().getPath().contains("/upload")
                                                        ? HttpMethod.POST
                                                        : exchange.getRequest().getMethod())
                                        )
                                        .build();

                                return chain.filter(mutatedExchange);
                            });
                })
                .switchIfEmpty(chain.filter(exchange)); // If not authenticated, just continue
    }
}
