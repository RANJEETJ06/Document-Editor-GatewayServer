package com.service.editorgatewayserver.filters;

import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class UserInfoFilter implements GlobalFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        System.out.println("Processing request: " + exchange.getRequest().getPath());

        return exchange.getPrincipal()
                .filter(principal -> principal instanceof OAuth2AuthenticationToken)
                .cast(OAuth2AuthenticationToken.class)
                .map(OAuth2AuthenticationToken::getPrincipal)
                .cast(OAuth2User.class)
                .flatMap(oauth2User -> {
                    String email = oauth2User.getAttribute("email");
                    String name = oauth2User.getAttribute("name");
                    String sub = oauth2User.getAttribute("sub");

                    ServerWebExchange mutatedExchange = exchange.mutate()
                            .request(builder -> builder
                                    // Force POST if the request is to /api/users (initial user creation)
                                    .method(exchange.getRequest().getURI().getPath().startsWith("/api/users")
                                            ? HttpMethod.POST
                                            : exchange.getRequest().getMethod())
                                    .headers(httpHeaders -> {
                                        httpHeaders.set("X-User-Email", email != null ? email : "");
                                        httpHeaders.set("X-User-Name", name != null ? name : "");
                                        httpHeaders.set("X-User-GoogleSub", sub != null ? sub : "");
                                    })
                            )
                            .build();

                    return chain.filter(mutatedExchange);
                })
                .switchIfEmpty(Mono.defer(() -> chain.filter(exchange)));
    }
}
