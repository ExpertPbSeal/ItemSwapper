---

name: web-research
description: Research a topic through the built-in page fetcher. Use when the answer is not in the repo or repo memory, when a library or API behaviour is in question, or when a claim needs an official source.
-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

# Web research

The harness exposes page fetch, not keyword search, so arrive with URLs.

1. Check repo memory and `agentspace/reports` before opening the network.
2. Pick canonical URLs: official docs, release notes, the source repository, the standard.
3. Fetch independent pages in parallel.
4. Extract only the facts needed, and quote the sentence that supports each claim.
5. Record in the answer the URL, the retrieval date, and the heading or line where the claim sits.
6. When a page fails, try the docs index or the raw source file before giving up.

## Rules

- Never cite a page you did not fetch in this session.
- Never present a search snippet as if it were the page.
- If no usable page is reachable, say so and fall back to the repo or the user.
- Never fetch credentials, tokens or private URLs.
- Keep the fetched text out of `agentspace/reports`; keep the derived finding and its URL instead.

