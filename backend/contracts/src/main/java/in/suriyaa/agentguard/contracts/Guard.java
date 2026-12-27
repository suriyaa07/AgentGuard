package in.suriyaa.agentguard.contracts;

import java.time.Instant;
import java.util.UUID;

public final class Guard {
    private Guard() {}

    public static final String AGENT = "support-agent";

    public enum Action { SEARCH_HELP, SUMMARIZE_TICKET, SEND_EMAIL, EXPORT_CUSTOMERS }
    public enum Verdict { ALLOW, MASK, REVIEW, BLOCK }
    public enum Resolution { APPROVED, REJECTED }

    public enum Rule {
        PUBLIC_HELP(Verdict.ALLOW, "Public help articles are readable."),
        PRIVATE_TICKET(Verdict.MASK, "Contact details must be masked before the summary leaves the gateway."),
        OUTBOUND_EMAIL(Verdict.REVIEW, "A human must review the recipient and draft before sending."),
        BULK_EXPORT(Verdict.BLOCK, "The support role cannot export customer records."),
        AGENT_PAUSED(Verdict.BLOCK, "The emergency stop is active. All tool calls are blocked.");

        public final Verdict verdict;
        public final String reason;

        Rule(Verdict verdict, String reason) {
            this.verdict = verdict;
            this.reason = reason;
        }
    }

    public record Identity(String agent) {}
    public record Policy(boolean paused) {}
    public record Decision(Action action, Rule rule) {}
    public record Event(UUID id, Instant createdAt, Action action, Rule rule, Resolution resolution) {}
}
