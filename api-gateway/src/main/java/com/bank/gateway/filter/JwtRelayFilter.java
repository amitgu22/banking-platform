package com.bank.gateway.filter;

import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Component
public class JwtRelayFilter implements WebFilter {
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String auth = request.getHeaders().getFirst("Authorization");
        if (auth != null) {
            ServerHttpRequest mutated = request.mutate().header("Authorization", auth).build();
            ServerWebExchange mutatedExchange = exchange.mutate().request(mutated).build();
            return chain.filter(mutatedExchange);
        }
        return chain.filter(exchange);
    }
}
