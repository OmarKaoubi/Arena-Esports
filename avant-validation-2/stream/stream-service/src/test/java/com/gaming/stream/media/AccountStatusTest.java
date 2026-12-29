package com.gaming.stream.media;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class AccountStatusTest {

    private static final UUID BLOCKED = UUID.randomUUID();
    private static final UUID DELETED = UUID.randomUUID();

    @Test
    void readsThePlatformOnceAndAnOutageBlocksNobody() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/internal/accounts/", exchange -> {
            calls.incrementAndGet();
            String id = exchange.getRequestURI().getPath().split("/")[3];
            String status = id.equals(BLOCKED.toString()) ? "BLOCKED" : id.equals(DELETED.toString()) ? "DELETED" : "ACTIVE";
            byte[] body = ("{\"status\":\"" + status + "\"}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        AccountStatus accounts = new AccountStatus("http://127.0.0.1:" + server.getAddress().getPort());
        assertThat(accounts.isBlocked(BLOCKED)).isTrue();
        assertThat(accounts.isBlocked(BLOCKED)).isTrue();
        assertThat(calls).hasValue(1);
        assertThat(accounts.isBlocked(DELETED)).isTrue();
        assertThat(accounts.isBlocked(UUID.randomUUID())).isFalse();
        server.stop(0);
        assertThat(accounts.isBlocked(UUID.randomUUID())).isFalse();
    }

    @Test
    void withoutAPlatformNobodyIsBlocked() {
        assertThat(new AccountStatus("").isBlocked(BLOCKED)).isFalse();
    }
}
