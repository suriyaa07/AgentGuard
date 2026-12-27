# Working on AgentGuard

Keep the sandbox runnable with `./dev` and synthetic data. The frontend is a React client in `frontend/src/app`. The backend uses Java 21 and a Maven reactor under `backend`.

- Route tool requests through the gateway. Define new actions and rules in the contracts module.
- Keep identity and policy checks ahead of execution. Include a denial or service failure test when introducing a new capability.
- Avoid storing raw tool inputs, output text or credentials in audit events.
- Keep runtime secrets and database files outside Git.
- Use the verification commands in README.md before publishing changes.
