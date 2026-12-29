package com.esport.api_gateway.config;

import org.reactivestreams.Publisher;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Spring Security répond 401 / 403 sans corps : la gateway ajoute l'explication, au format Problem Details. */
@Component
public class EmptyRefusalFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        var original = exchange.getResponse();
        var response = new ServerHttpResponseDecorator(original) {
            @Override
            public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                var code = getStatusCode();
                if (code == null || (code.value() != 401 && code.value() != 403)) return super.writeWith(body);
                HttpStatus status = HttpStatus.valueOf(code.value());
                return super.writeWith(Flux.from(body).cast(DataBuffer.class).switchIfEmpty(Mono.fromSupplier(() -> {
                    byte[] problem = Problems.body(status, SecurityProblems.detail(status), exchange.getRequest().getPath().value());
                    getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
                    getHeaders().setContentLength(problem.length);
                    return bufferFactory().wrap(problem);
                })));
            }
        };
        return chain.filter(exchange.mutate().response(response).build());
    }

    /** Avant NettyWriteResponseFilter (-1), qui écrit la réponse du service. */
    @Override
    public int getOrder() {
        return -2;
    }
}
