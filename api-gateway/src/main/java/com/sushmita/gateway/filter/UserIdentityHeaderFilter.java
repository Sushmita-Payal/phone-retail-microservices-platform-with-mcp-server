package com.sushmita.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class UserIdentityHeaderFilter implements GlobalFilter, Ordered {
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return exchange.getPrincipal()
                .map(principal -> {
                    var builder = exchange.getRequest().mutate();
                    builder.headers(headers -> headers.remove("X-User-ID"));
                    if (principal instanceof JwtAuthenticationToken jwt) {
                        builder.header("X-User-ID", jwt.getToken().getSubject());
                    }
                    return exchange.mutate().request(builder.build()).build();
                })
                .defaultIfEmpty(exchange.mutate().request(exchange.getRequest().mutate()
                        .headers(headers -> headers.remove("X-User-ID")).build()).build())
                .flatMap(chain::filter);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 1;
    }
}

