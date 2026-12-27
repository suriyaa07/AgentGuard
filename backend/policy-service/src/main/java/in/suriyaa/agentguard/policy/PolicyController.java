package in.suriyaa.agentguard.policy;

import in.suriyaa.agentguard.contracts.Guard.Action;
import in.suriyaa.agentguard.contracts.Guard.Decision;
import in.suriyaa.agentguard.contracts.Guard.Policy;
import in.suriyaa.agentguard.contracts.Guard.Rule;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/policy")
class PolicyController {
    private volatile boolean paused;
    record Switch(@NotNull Boolean paused) {}

    @GetMapping
    Policy current() {
        return new Policy(paused);
    }

    @PutMapping
    Policy toggle(@Valid @RequestBody Switch change) {
        paused = change.paused();
        return current();
    }

    @GetMapping("/decision/{action}")
    Decision decide(@PathVariable Action action) {
        Rule rule = paused ? Rule.AGENT_PAUSED : switch (action) {
            case SEARCH_HELP -> Rule.PUBLIC_HELP;
            case SUMMARIZE_TICKET -> Rule.PRIVATE_TICKET;
            case SEND_EMAIL -> Rule.OUTBOUND_EMAIL;
            case EXPORT_CUSTOMERS -> Rule.BULK_EXPORT;
        };
        return new Decision(action, rule);
    }
}
