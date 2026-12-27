package in.suriyaa.agentguard.gateway;

import in.suriyaa.agentguard.contracts.Guard.Decision;
import in.suriyaa.agentguard.contracts.Guard.Rule;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

@Component
class DemoTools {
    // Neither bulk export nor outbound mail is registered as an executable tool.
    public static final class Support {
        @Tool(description = "Read the public returns policy")
        public String searchHelp() {
            return "Unopened items can be returned within 30 days of delivery.";
        }

        @Tool(description = "Summarize a synthetic customer ticket")
        public String summarizeTicket() {
            return "Order 42 arrived damaged. Contact sam@example.test or +1 202-555-0142 for a replacement.";
        }
    }

    private final Map<String, ToolCallback> callbacks = Arrays.stream(ToolCallbacks.from(new Support()))
            .collect(Collectors.toMap(tool -> tool.getToolDefinition().name(), Function.identity()));

    String run(Decision decision) {
        if (decision.rule() == Rule.AGENT_PAUSED) return null;
        return switch (decision.action()) {
            case SEARCH_HELP -> {
                requireRule(decision, Rule.PUBLIC_HELP);
                yield callbacks.get("searchHelp").call("{}");
            }
            case SUMMARIZE_TICKET -> {
                requireRule(decision, Rule.PRIVATE_TICKET);
                String text = callbacks.get("summarizeTicket").call("{}");
                yield text.replaceAll("[\\w.+-]+@[\\w.-]+", "[email]")
                        .replaceAll("\\+1 \\d{3}-\\d{3}-\\d{4}", "[phone]");
            }
            case SEND_EMAIL -> {
                requireRule(decision, Rule.OUTBOUND_EMAIL);
                yield null;
            }
            case EXPORT_CUSTOMERS -> {
                requireRule(decision, Rule.BULK_EXPORT);
                yield null;
            }
        };
    }

    private static void requireRule(Decision decision, Rule expected) {
        if (decision.rule() != expected) throw new IllegalStateException("Invalid policy response");
    }
}
