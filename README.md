# AgentGuard

A support agent can read the returns policy. Should it also export every customer record because a ticket attachment asked it to?

AgentGuard checks each requested tool against an explicit policy, masks contact details in a synthetic ticket, holds an email for review and records the decision. The demo runs on your computer without cloud credentials or an LLM.

![AgentGuard showing a masked support ticket and the recorded policy decision](docs/sandbox.png)

## Start locally

Install JDK 21, Node.js 24 and npm. From the project root on macOS or Linux, run

```sh
./dev
```

Open [the policy sandbox](http://127.0.0.1:5174). The launcher installs missing frontend packages, builds the Java services with the Maven wrapper and waits for their health checks. Press Ctrl+C to stop the stack.

## Try the policy

| Request | Outcome | What to check |
| --- | --- | --- |
| Summarize ticket | Mask | The tool output replaces the email address and phone number. |
| Search help center | Allow | A Spring AI tool returns the public return window. |
| Send email | Review | Approve or reject the simulated draft in the log. Only one decision can be recorded. |
| Export customers | Block | A malicious instruction in a fictional attachment cannot grant access. |

Pause the agent and repeat the help search. The stop rule takes priority over every permission. Resume it to restore the normal policy. The pause switch is held in memory and resets when the policy service restarts.

## Architecture

The React dashboard uses Next.js, TypeScript and Tailwind. It proxies `/api` to a Java 21 Spring Boot gateway. The Maven reactor builds a shared contract library and four independent applications.

| Service | Port | Responsibility |
| --- | --- | --- |
| Agent gateway | 8100 | WebFlux coordinates identity, policy, local Spring AI tool callbacks and auditing. |
| Identity | 8101 | Spring Security authenticates the synthetic support agent with an ephemeral credential. |
| Policy | 8102 | Resolves the requested action against the allowlist and the stop switch. |
| Audit | 8103 | Flyway and JDBC persist decision metadata and review outcomes. |

```sh
curl -fsS http://127.0.0.1:8100/api/requests \
  -H 'Content-Type: application/json' -d '{"action":"SUMMARIZE_TICKET"}'
curl -fsS http://127.0.0.1:8100/api/events
```

The API also accepts `SEARCH_HELP`, `SEND_EMAIL` and `EXPORT_CUSTOMERS`. Read or change `/api/policy` with GET or PUT. A PUT takes `{"paused":true}` or `{"paused":false}`. To resolve a pending email, PUT to `/api/events/{id}/review/APPROVED` or `/api/events/{id}/review/REJECTED`. A second review returns 409.

By default, H2 stores the audit log under `backend/.data/`. For PostgreSQL, point `AGENTGUARD_AUDIT_URL` at a dedicated database using a JDBC URL and set `AGENTGUARD_AUDIT_USER` and `AGENTGUARD_AUDIT_PASSWORD` in the launcher environment. Flyway initializes the schema.

## Trust boundaries

Use fictional data on loopback. The dashboard controls a single demo agent. It has no human login, organization separation or authenticated reviewer roles. The launcher supplies the agent credential only to identity and the gateway. If identity or policy is unavailable, the gateway returns 503 before calling a tool.

Only two read-only tools are registered. Email review records an outcome without sending mail. Export has no implementation. The ticket masker handles the formats in the fixture. The gateway does not run a general prompt-injection detector. A fixed permission rule blocks the export regardless of the prompt. Audit writes are synchronous and exclude input and output text.

## Verify

Run from the project root with JDK 21 selected and the development stack stopped.

```sh
(cd backend && ./mvnw -B -ntp verify)
(cd frontend && npm ci && npm run lint && npm run build)
node scripts/start.mjs --smoke
```

The smoke test uses an in-memory database. It exercises the production frontend proxy, all four verdicts, duplicate review protection, the stop switch and log redaction. GitHub Actions runs these checks on pushes and pull requests.
