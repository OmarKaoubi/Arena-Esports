package com.esport.api_gateway.config;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

/** Erreurs produites par la gateway, au format Problem Details (RFC 9457). « message » répète « detail » pour les sites. */
final class Problems {

    private Problems() {
    }

    static byte[] body(HttpStatus status, String detail, String path) {
        return ("{\"type\":\"about:blank\",\"title\":\"%s\",\"status\":%d,\"detail\":\"%s\",\"instance\":\"%s\",\"message\":\"%s\"}"
                .formatted(status.getReasonPhrase(), status.value(), escape(detail), escape(path), escape(detail)))
                .getBytes(StandardCharsets.UTF_8);
    }

    static Mono<Void> write(ServerWebExchange exchange, HttpStatus status, String detail) {
        var response = exchange.getResponse();
        if (!response.setStatusCode(status)) return Mono.empty();      // réponse déjà partie
        response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        byte[] body = body(status, detail, exchange.getRequest().getPath().value());
        response.getHeaders().setContentLength(body.length);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
    }

    private static String escape(String text) {
        StringBuilder out = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (c == '"' || c == '\\') out.append('\\').append(c);
            else if (c < 0x20) out.append(' ');
            else out.append(c);
        }
        return out.toString();
    }
}
