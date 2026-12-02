---

name: round-report
description: Write a dated analysis report for the current round. Use when the user asks for an analysis, an audit, a review, or a written summary of what changed and why.
---------------------------------------------------------------------------------------------------------------------------------------------------------------------------

# Round report

Produce one report file and leave the evidence path in the reply.

1. Collect the round inputs: files changed, commands run, exit statuses, and the values quoted from source.
2. Choose the path `agentspace/reports/YYYY-MM-DD-<slug>.md`, using the current date and a four word slug.
3. Write the file using the section order from the reports instruction file.
4. Put each finding's evidence inline; move long raw output to `agentspace/temp/` and link it relatively.
5. List every check that did not run and the reason, in the Evidence section.
6. Reply in Chinese with the report path, the headline findings, and the open questions.

Rules
- Never write a report at the repository root.
- Never claim a check passed unless the exit status is recorded.
- If the round produced no durable finding, say so and skip the file.
