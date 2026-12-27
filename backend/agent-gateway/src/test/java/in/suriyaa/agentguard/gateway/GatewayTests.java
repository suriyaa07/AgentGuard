package in.suriyaa.agentguard.gateway;

import in.suriyaa.agentguard.contracts.Guard.*;
import java.net.InetSocketAddress;
import java.time.Duration;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;

class GatewayTests {
    private final DemoTools tools = new DemoTools();

    @Test
    void masksContactDataBeforeReturningOutput() {
        assertThat(tools.run(new Decision(Action.SUMMARIZE_TICKET, Rule.PRIVATE_TICKET)))
                .contains("[email]", "[phone]").doesNotContain("sam@", "555-0142");
    }

    @Test
    void heldAndBlockedActionsCannotRun() {
        assertThat(tools.run(new Decision(Action.SEND_EMAIL, Rule.OUTBOUND_EMAIL))).isNull();
        assertThat(tools.run(new Decision(Action.EXPORT_CUSTOMERS, Rule.BULK_EXPORT))).isNull();
        assertThat(tools.run(new Decision(Action.SEARCH_HELP, Rule.AGENT_PAUSED))).isNull();
        assertThatThrownBy(() -> tools.run(new Decision(Action.EXPORT_CUSTOMERS, Rule.PUBLIC_HELP)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsAnUnavailablePolicyServiceBeforeAnyToolCall() throws Exception {
        var upstream = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        upstream.createContext("/internal/identity", exchange -> {
            byte[] body = "{\"agent\":\"support-agent\"}".getBytes();
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        upstream.createContext("/internal/policy", exchange -> {
            exchange.sendResponseHeaders(503, -1);
            exchange.close();
        });
        upstream.start();
        try {
            String url = "http://127.0.0.1:" + upstream.getAddress().getPort();
            var gateway = new GatewayController(url, url, url, "test", new DemoTools() {
                @Override String run(Decision decision) { throw new AssertionError("Tool executed"); }
            });
            assertThatThrownBy(() -> gateway.evaluate(new GatewayController.Request(Action.SEARCH_HELP))
                    .block(Duration.ofSeconds(8))).isInstanceOfSatisfying(ResponseStatusException.class,
                    error -> assertThat(error.getStatusCode().value()).isEqualTo(503));
        } finally {
            upstream.stop(0);
        }
    }
}
