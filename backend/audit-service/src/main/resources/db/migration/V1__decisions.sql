CREATE TABLE decisions (
    id UUID PRIMARY KEY,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    tool_name VARCHAR(40) NOT NULL,
    rule_name VARCHAR(40) NOT NULL,
    resolution VARCHAR(16),
    reviewed_at TIMESTAMP WITH TIME ZONE,
    CHECK (resolution IS NULL OR (rule_name = 'OUTBOUND_EMAIL' AND resolution IN ('APPROVED','REJECTED')))
);

CREATE INDEX decisions_by_time ON decisions (created_at DESC);
