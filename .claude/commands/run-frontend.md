---
description: Start the Angular dev server with the backend proxy
---

Start the frontend dev server.

First check whether `http://localhost:4200` already answers — the user usually has the dev server running already. If so, report that and do not start a second one.

Otherwise, from the `frontend/` directory, run `npm run start:dev` **in the background** (long-running). This serves Angular with `proxyconfig.json`, which proxies `/api` and `/websocket` to the backend on port 8080.

The backend should be running for API calls and the websocket to work — if it isn't, mention that `/run-backend` starts it. After launching, report the local URL the dev server prints.
