---
description: Run backend and frontend tests for a single domain
argument-hint: <domain> (e.g. train, track, scenario)
---

Run the tests scoped to the `$ARGUMENTS` domain on both sides.

1. **Backend**: from the project root, run the matching JUnit tests via `./mvnw test -Dtest='*<Domain>*'`, where `<Domain>` is `$ARGUMENTS` with a capitalized first letter (the pattern is case-sensitive: `*Train*` matches `TrainResourceTest`, `*train*` does not). If unsure which classes exist, list `src/test/java/**` first and pick the ones for this domain.
2. **Frontend**: from `frontend/`, run the matching specs. Locate `*.spec.ts` under `frontend/src/app/**/$ARGUMENTS*/` and run them once with Vitest: `npm test -- --watch=false --include='<path to spec or folder>'`.
3. Summarize pass/fail for each side. On failures, show the relevant output; do not auto-fix unless asked.
