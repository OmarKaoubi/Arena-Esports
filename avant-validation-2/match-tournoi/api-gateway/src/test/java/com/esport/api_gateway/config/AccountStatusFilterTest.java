package com.esport.api_gateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.security.Principal;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Un compte bloqué ou supprimé ne passe plus, quel que soit le microservice demandé. */
class AccountStatusFilterTest {

    private final AtomicInteger forwarded = new AtomicInteger();
    private final AtomicInteger lookups = new AtomicInteger();

    private MockServerWebExchange send(AccountStatusFilter filter, String player) {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/coaching/bookings/me"));
        ServerWebExchange seen = player == null ? exchange
                : exchange.mutate().principal(Mono.just((Principal) () -> player)).build();
        filter.filter(seen, e -> Mono.fromRunnable(forwarded::incrementAndGet)).block();
        return exchange;
    }

    private AccountStatusFilter filter(Function<String, Mono<String>> status) {
        return new AccountStatusFilter((String id) -> {
            lookups.incrementAndGet();
            return status.apply(id);
        });
    }

    @Test
    void blockedAndDeletedAccountsAreRefusedWithAClearMessage() {
        for (String[] c : new String[][]{{"BLOCKED", "bloqué"}, {"DELETED", "supprimé"}}) {
            var response = send(filter(id -> Mono.just(c[0])), "p-1").getResponse();
            assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
            String body = response.getBodyAsString().block();
            assertTrue(body.contains(c[1]), body);
        }
        assertEquals(0, forwarded.get());
    }

    @Test
    void activeAccountsAndVisitorsPassAndTheStatusIsCached() {
        AccountStatusFilter filter = filter(id -> Mono.just("ACTIVE"));
        send(filter, "p-1");
        send(filter, "p-1");
        send(filter, null);
        assertEquals(3, forwarded.get());
        assertEquals(1, lookups.get());
    }

    @Test
    void anOutageOfTheAccountServiceDoesNotLockEveryoneOut() {
        send(filter(id -> Mono.error(new IllegalStateException("arrêté"))), "p-1");
        send(filter(id -> Mono.never()), "p-2");
        assertEquals(2, forwarded.get());
    }
}
