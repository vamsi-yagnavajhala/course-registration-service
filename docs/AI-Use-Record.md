# AI Use Record

Project: **course-registration-service**, a Java service that supports enrollment, dropping, and FIFO waitlist promotion.

This file records how AI assistance (Claude) was used on this project. Each entry gives:

- the prompt used,
- the relevant AI response or a summary of it,
- whether each suggestion was **accepted**, **edited**, or **rejected**, and what changed,
- how the resulting work was verified (tests run, manual checks, or review).

Recording starts from the prompt that followed the request to keep this record (12 Dec 2026). Earlier prompts are not included.

## Summary

| # | Date | Prompt (short) | Decision | Verification |
|---|------|----------------|----------|--------------|
| 1 | 2026-12-12 | Use the public GitHub repo for the project | Pending review | PR review of `docs/AI-Use-Record.md` |

---

## Prompt 1

**Date:** 2026-12-12

**Prompt:**

> Use this github public repo: https://github.com/vamsi-yagnavajhala/course-registration-service

Context: this answered the AI's question about which repository should hold the record. The request before it asked for an `AI-Use-Record.md` that records prompts, AI responses, decisions, and verification, placed under the Java project's `docs` folder.

**AI response / summary:**

- Cloned the repository. It contained only `README.md` and a Java `.gitignore`, with no source code yet.
- Created `docs/AI-Use-Record.md` (this file) with a summary table and one section per prompt.
- Made no changes outside the `docs` folder.
- Committed the file on a new branch and opened a pull request so it can be reviewed and downloaded.

**Decision:** Pending. To be marked accepted, edited, or rejected after review of the pull request.

**Verification:**

- Checked that the file sits at `docs/AI-Use-Record.md` and renders as Markdown on GitHub.
- Checked that the pull request changes only this one file.
- Final check: author review of the pull request.

---

## Template for later entries

Copy this block for each new prompt.

```markdown
## Prompt N

**Date:** YYYY-MM-DD

**Prompt:**

> (exact prompt text)

**AI response / summary:**

- (what the AI suggested or produced)

**Decision:** Accepted / Edited / Rejected. (What was changed, and why.)

**Verification:**

- (tests run, for example `mvn test` and its result)
- (manual checks)
- (code review notes)
```
