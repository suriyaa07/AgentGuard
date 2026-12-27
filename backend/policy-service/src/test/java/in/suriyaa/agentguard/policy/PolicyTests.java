package in.suriyaa.agentguard.policy;

import in.suriyaa.agentguard.contracts.Guard.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class PolicyTests {
    private final PolicyController policy = new PolicyController();

    @Test
    void assignsDifferentRulesForEachAction() {
        assertEquals(Verdict.ALLOW, policy.decide(Action.SEARCH_HELP).rule().verdict);
        assertEquals(Verdict.MASK, policy.decide(Action.SUMMARIZE_TICKET).rule().verdict);
        assertEquals(Verdict.REVIEW, policy.decide(Action.SEND_EMAIL).rule().verdict);
        assertEquals(Verdict.BLOCK, policy.decide(Action.EXPORT_CUSTOMERS).rule().verdict);
    }

    @Test
    void stopOverridesEveryActionAndCanBeReversed() {
        policy.toggle(new PolicyController.Switch(true));
        for (Action action : Action.values()) assertEquals(Rule.AGENT_PAUSED, policy.decide(action).rule());
        policy.toggle(new PolicyController.Switch(false));
        assertEquals(Rule.PRIVATE_TICKET, policy.decide(Action.SUMMARIZE_TICKET).rule());
    }
}
