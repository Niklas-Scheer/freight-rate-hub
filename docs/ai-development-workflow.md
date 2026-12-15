# AI-assisted development workflow

This repository is an AI-assisted starting point. Do not describe the initial scaffold as independently hand-written or production-tested. `AGENTS.md` gives Codex the project's constraints; it does not replace developer review.

Suggested workflow for each change:

1. Define a concrete issue with acceptance criteria and examples.
2. Ask Codex to inspect relevant code and tests, propose a small implementation and identify edge cases.
3. Review the diff: monetary precision, validity, concurrency, error handling, security and scope.
4. Run checks locally. Inspect failed tests rather than weakening them.
5. Commit a coherent change with a descriptive message. Document any important trade-off in an ADR.

Keep a short record of actual work: issue, assistant proposal, decisions made by the developer, rejected suggestions, checks executed and outcome. Do not fabricate prompts, review decisions or test results to impress an employer.

Useful first prompt:

> Read AGENTS.md, README.md, docs/business-rules.md and docs/backlog.md. Inspect the existing code and run the test suite. Report build or runtime problems before changing features. Fix one problem at a time, add focused tests, and explain each change. Do not introduce new dependencies without a concrete reason. Do not commit or push.
