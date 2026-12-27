package in.suriyaa.agentguard.gateway;

import in.suriyaa.agentguard.contracts.Guard;
import in.suriyaa.agentguard.contracts.Guard.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api")
class GatewayController {
    record Request(@NotNull Action action) {}
    record Switch(@NotNull Boolean paused) {}
    record Result(UUID id, Instant createdAt, Action action, String agent, Verdict verdict,
                  Rule rule, String reason, Resolution resolution, String output) {
        static Result from(Event event, String output) {
            return new Result(event.id(), event.createdAt(), event.action(), Guard.AGENT,
                    event.rule().verdict, event.rule(), event.rule().reason, event.resolution(), output);
        }
    }

    private final WebClient identity;
    private final WebClient policy;
    private final WebClient audit;
    private final DemoTools tools;

    GatewayController(@Value("${agentguard.identity}") String identityUrl,
                      @Value("${agentguard.policy}") String policyUrl,
                      @Value("${agentguard.audit}") String auditUrl,
                      @Value("${agentguard.demo-key}") String key, DemoTools tools) {
        this.identity = WebClient.builder().baseUrl(identityUrl)
                .defaultHeaders(h -> h.setBasicAuth(Guard.AGENT, key)).build();
        this.policy = WebClient.create(policyUrl);
        this.audit = WebClient.create(auditUrl);
        this.tools = tools;
    }

    @PostMapping("/requests")
    Mono<Result> evaluate(@Valid @RequestBody Request request) {
        // The browser selects an action, never the identity or the verdict.
        return required(identity.get().uri("/internal/identity").retrieve().bodyToMono(Identity.class)
                .filter(agent -> Guard.AGENT.equals(agent.agent())))
                .flatMap(agent -> required(policy.get().uri("/internal/policy/decision/{action}", request.action())
                        .retrieve().bodyToMono(Decision.class)
                        .filter(d -> d.action() == request.action() && d.rule() != null)))
                .flatMap(decision -> {
                    String output = tools.run(decision);
                    return required(audit.post().uri("/internal/events").bodyValue(decision)
                            .retrieve().bodyToMono(Event.class)).map(event -> Result.from(event, output));
                });
    }

    @GetMapping("/events")
    Mono<List<Result>> events() {
        return required(audit.get().uri("/internal/events").retrieve().bodyToFlux(Event.class)
                .map(e -> Result.from(e, null)).collectList());
    }

    @GetMapping("/policy")
    Mono<Policy> policy() {
        return required(policy.get().uri("/internal/policy").retrieve().bodyToMono(Policy.class));
    }

    @PutMapping("/policy")
    Mono<Policy> toggle(@Valid @RequestBody Switch change) {
        return required(policy.put().uri("/internal/policy").bodyValue(change)
                .retrieve().bodyToMono(Policy.class));
    }

    @PutMapping("/events/{id}/review/{resolution}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    Mono<Void> review(@PathVariable UUID id, @PathVariable Resolution resolution) {
        return required(audit.put().uri("/internal/events/{id}/review/{resolution}", id, resolution)
                .retrieve().toBodilessEntity()).then();
    }

    private static <T> Mono<T> required(Mono<T> response) {
        return response.timeout(Duration.ofSeconds(4))
                .switchIfEmpty(Mono.error(new IllegalStateException("Empty upstream response")))
                .onErrorMap(error -> new ResponseStatusException(
                        error instanceof WebClientResponseException.Conflict
                                ? HttpStatus.CONFLICT : HttpStatus.SERVICE_UNAVAILABLE));
    }
}
