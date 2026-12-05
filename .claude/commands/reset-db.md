---
description: Back up and reset the local H2 database so Flyway re-runs migrations from scratch
---

Reset the local H2 database. Use this when the existing DB file fails to apply a new migration cleanly, or Hibernate validation fails against a stale schema.

The database lives in the user's home directory, **not** in the repository: `~/.cc/data/controlcenter-db.mv.db` (`home.dir` and `quarkus.datasource.jdbc.url` in `src/main/resources/application.properties` — check them first in case they changed). A `data/` folder in the repo root is a leftover and is not used by the app.

This is destructive to local data — confirm with the user before deleting anything, and name the full paths.

Steps:
1. Make sure the backend is stopped (the H2 file uses `DB_CLOSE_DELAY=-1`, so it stays locked by a live process). If it is running, ask the user to stop it; do not kill Java processes yourself.
2. Back up the current DB: copy `~/.cc/data/controlcenter-db.mv.db` (and `controlcenter-db.trace.db` if present) to a new timestamped name in the same folder, e.g. `controlcenter-db-bak-<yyyy-MM-dd-HHmm>.mv.db`. Verify the copy exists before continuing.
3. Delete `~/.cc/data/controlcenter-db.mv.db` and `~/.cc/data/controlcenter-db.trace.db`. Leave all other files in that folder untouched.
4. Tell the user to restart the backend (`/run-backend`). On startup Flyway (`migrate-at-start=true`) recreates the schema from `src/main/resources/db/migration/`.

Report what was backed up and removed.
