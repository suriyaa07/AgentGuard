package in.suriyaa.agentguard.identity;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "agentguard.demo-key=local-test")
class IdentityTests {
    @LocalServerPort int port;

    @Test
    void requiresTheConfiguredCredential() throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/internal/identity"));
        var client = HttpClient.newHttpClient();
        var handler = HttpResponse.BodyHandlers.ofString();
        assertEquals(401, client.send(request.build(), handler).statusCode());
        var key = Base64.getEncoder().encodeToString("support-agent:local-test".getBytes());
        var valid = client.send(request.header("Authorization", "Basic " + key).build(), handler);
        assertEquals(200, valid.statusCode());
        assertEquals("{\"agent\":\"support-agent\"}", valid.body());
    }
}
