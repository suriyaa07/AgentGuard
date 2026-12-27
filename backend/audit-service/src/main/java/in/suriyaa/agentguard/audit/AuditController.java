package in.suriyaa.agentguard.audit;

import in.suriyaa.agentguard.contracts.Guard.Action;
import in.suriyaa.agentguard.contracts.Guard.Decision;
import in.suriyaa.agentguard.contracts.Guard.Event;
import in.suriyaa.agentguard.contracts.Guard.Resolution;
import in.suriyaa.agentguard.contracts.Guard.Rule;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/internal/events")
class AuditController {
    private final JdbcTemplate db;

    AuditController(JdbcTemplate db) {
        this.db = db;
    }

    @GetMapping
    List<Event> recent() {
        return db.query("""
                SELECT id, created_at, tool_name, rule_name, resolution
                FROM decisions ORDER BY created_at DESC LIMIT 50
                """, (rs, row) -> {
            String resolution = rs.getString("resolution");
            return new Event(rs.getObject("id", UUID.class), rs.getTimestamp("created_at").toInstant(),
                    Action.valueOf(rs.getString("tool_name")), Rule.valueOf(rs.getString("rule_name")),
                    resolution == null ? null : Resolution.valueOf(resolution));
        });
    }

    @PostMapping
    Event append(@RequestBody Decision d) {
        if (d.action() == null || d.rule() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        db.update("INSERT INTO decisions (id, created_at, tool_name, rule_name) VALUES (?, ?, ?, ?)",
                id, java.sql.Timestamp.from(now), d.action().name(), d.rule().name());
        return new Event(id, now, d.action(), d.rule(), null);
    }

    @PutMapping("/{id}/review/{resolution}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void review(@PathVariable UUID id, @PathVariable Resolution resolution) {
        int changed = db.update("""
                UPDATE decisions SET resolution = ?, reviewed_at = CURRENT_TIMESTAMP
                WHERE id = ? AND rule_name = 'OUTBOUND_EMAIL' AND resolution IS NULL
                """, resolution.name(), id);
        if (changed != 1) throw new ResponseStatusException(HttpStatus.CONFLICT);
    }
}
