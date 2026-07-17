package com.internlink.internlink_ai_service.service.ai;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetSocketAddress;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeminiDraftGeneratorTimeoutTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void generateDraftFailsFastRatherThanHangingWhenTheProviderNeverResponds() throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            try {
                Thread.sleep(5000);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            exchange.sendResponseHeaders(200, 0);
            exchange.close();
        });
        server.start();

        GeminiDraftGenerator generator = new GeminiDraftGenerator(
                "test-api-key",
                "gemini-2.0-flash",
                "http://localhost:" + server.getAddress().getPort(),
                200,
                200);

        long start = System.currentTimeMillis();
        assertThatThrownBy(() -> generator.generateDraft("draft me a cover letter"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.BAD_GATEWAY));
        long elapsedMs = System.currentTimeMillis() - start;

        assertThat(elapsedMs).isLessThan(4000);
    }
}
