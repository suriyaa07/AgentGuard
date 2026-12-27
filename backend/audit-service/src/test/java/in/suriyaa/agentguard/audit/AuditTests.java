package in.suriyaa.agentguard.audit;

import in.suriyaa.agentguard.contracts.Guard.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:audit")
@Transactional
class AuditTests {
    @Autowired AuditController audit;

    @Test
    void recordsOneReviewPerPendingEmail() {
        var held = audit.append(new Decision(Action.SEND_EMAIL, Rule.OUTBOUND_EMAIL));
        audit.review(held.id(), Resolution.APPROVED);
        assertThat(audit.recent().getFirst().resolution()).isEqualTo(Resolution.APPROVED);
        assertThatThrownBy(() -> audit.review(held.id(), Resolution.REJECTED))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void cannotOverrideABlockedExport() {
        var blocked = audit.append(new Decision(Action.EXPORT_CUSTOMERS, Rule.BULK_EXPORT));
        assertThatThrownBy(() -> audit.review(blocked.id(), Resolution.APPROVED))
                .isInstanceOf(ResponseStatusException.class);
    }
}
