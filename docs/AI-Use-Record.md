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
| 2 | 2026-12-12 | Generate a design doc from the assignment and my design decisions | Edited | Author reviewed the gap list and outline (see prompt 3) |
| 3 | 2026-12-12 | Answers to the gap questions and outline changes | Edited | Author reviewed `docs/DESIGN.md` (see prompt 4) |
| 4 | 2026-12-12 | Change invalid-ID message, centralize messages, recheck design | Pending review | Doc rechecked against the PDF and author inputs; author review |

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

## Prompt 2

**Date:** 2026-12-12

**Prompt:**

> Generate a design doc md file for attached project assignment.
> In addition to the document, refer below design decisions and assumptions while generating the prompt. If there are any contradictions between my decision and attached document, get clarification before proceeding.
>
> We are going to have a global learner registry set by default with below details
>
> learnerID - will be an integer with 1 to 20,
> learnerName - will be set as learner_<id>
> coursesCompleted - assign CS101, CS102 courses as fixed values and making sure atleast 15 of them have should have both courses
>
> Below are the features I will be creating for a single course offering:
> enroll - will be accepting learnerID and displays the response as "<learnerName> is enrolled." drop - will be accepting learnerID as input and display the text: "<learnerName> is dropped." Learner name is retrieved from global registry data. promote (FIFO waitlist promotion) - This will be called from drop as one of the eligible learner drops, automatically next eligible waitlisted learner will be promoted from waitlist to enrolled state based on in memory data. As this method is called in conjunction with drop, additional message "<learnerName> is enrolled" should be added next to dropped message.
>
> Rules / Assumptions:
>
> Learner should be available in global learning registry and satisfy a pre-requisite rule such as prior completion of foundation course If eligible, then learner can enroll If not eligible, then learner should be informed about pre-requisite rule and will not be enrolled nor added to waitlist. To maintain single unique enrollment for a single learner, our assumption is, learner is registered uniquely prior to applying for enrollment and have a unique learnerID. An eligible learner once enrolled cannot join the waitlist again for the single course offered Enrollment is allowed with a predetermined capacity and once enrollment capacity is reached, learners will be moved to predetermined waitlist capacity. We are going with an assumption of 5 enrollments and 3 waitlist requests. Once an enrolled learner dropped, eligible waitlist learner will be enrolled in FIFO order.
> Pre-requisite course is set as CS101,CS102 and current course is CS201.
> Dropped learner cannot enroll again.
> Dropping a waitlisted learner removed them from the waitlist queue and they cannot re-enroll.
> If learner can't join a wailist with an error, they can join back once waitlisting opens at a later stage if available (meaning earlier learner's dropped).
>
> Technology
> I am going to use Java for development, Maven for build purposes and Junit as testing framework during development. I am not going to build any frontend and use Java CLI as suggested in the pdf document.
>
> Before you create any design document, share me the sections that will be created as part of this design, I will review and update, accordingly design document can be created.
>
> Don't implement any of this design yet, as we are still reviewing and finalizing the design.

Attachment: the assignment PDF, "Focused AI-Assisted Engineering Assessment: Course Waitlist".

**AI response / summary:**

- Read the assignment PDF and compared it with the design decisions above. Found no direct contradiction, but listed gaps the assignment requires to be stated:
  - The skip-or-retain policy for an ineligible learner at the front of the waitlist (required by the assignment, even though the stated rules keep ineligible learners out of the waitlist).
  - Whether the prerequisite needs both CS101 and CS102, and the exact course data for the learners who do not have both.
  - Messages for the waitlisted case, a full waitlist, duplicate enroll requests, a dropped learner trying again, an unknown or invalid learner ID, and repeated or invalid drops.
  - The CLI shape (an interactive session is needed so in-memory state lasts across commands), the concurrency approach, and the Java version.
- Proposed a section outline for `docs/DESIGN.md` and asked for review before writing it.
- Wrote no design document and no Java code.

**Decision:** Edited. The author accepted the defaults for points 2 to 6, and accepted point 1 with a note that the skip policy affects tests only. For point 7, the word "promotion" is not printed. For point 8, the CLI must print status after each successful enroll or drop, and messages must show the learner ID with the name. The "Seed data" section was removed from the outline. The registry data moves to a separate file linked from the README, and the design instead says the registry is seeded inside the CLI at start-up. See prompt 3.

**Verification:**

- Checked each assignment acceptance criterion and deliverable against the stated decisions by hand.
- Final check: author review of the questions and the outline.

---

## Prompt 3

**Date:** 2026-12-12

**Prompt:**

> My Responses below:
>
> 1. have recheck eligibiity during promotion. This cannot happen based on rules, but we will have test only impact for this rule.
> 2. ok
> 3. ok
> 4. ok
> 5. ok
> 6. ok, cover these edge cases
> 7. ok, Every message ends with a period. Promotion word need not be printed any where.
> 8. Yes. CLI should be used and CLI state lives only in memory. CLI should be an interactive session that reads commands until exit. CLI should show status based on above rules/assumptions after successful enroll or drop . I agree with CLI input format. Also, lets update CLI to show <learnerID> with <learnerName> is enrolled / dropped / whitelisted as response instead of <learnerName>. Global Registry Data should be available in a separate md file with a link to this md file in README during implementation, to help with testing of this function.
>
> Proposed outline for docs/DESIGN.md
> Remove Seed data section (the learner registry table) from Design, as I am planning to add it in separate doc with link in README .
> But let's mention Learner registry would be registered with in CLI at the start (in Service boundary and components section while writing design)

**AI response / summary:**

- Wrote `docs/DESIGN.md` with the 12 approved sections: overview and scope, assumptions and policies, service boundary and components, data model, operations and API, invariants, promotion rule, concurrency and persistence, error handling, testing strategy, build and run, trade-offs and limitations.
- Took "whitelisted" to mean waitlisted. Chose the message format `Learner <id> (<name>) is enrolled.` to show the ID with the name.
- Status is printed only after successful enroll, waitlist or drop results, and on the `status` command.
- The skip policy re-checks eligibility at promotion and is tested by injecting a test `PrerequisiteRule`.
- Left the registry table out of the design. The design refers to `docs/LEARNER-REGISTRY.md`, to be added during implementation, and states that the registry is seeded in the CLI program at start-up.
- Proposed `synchronized` service methods plus one concurrency test. Wrote no Java code.

**Decision:** Edited. The author approved most of the design. They replaced `Invalid learner ID.` with `<learnerId> is not registered.` and asked for every message to be planned in one central place. See prompt 4.

**Verification:**

- Checked each of the author's 8 answers and both outline changes against the document by hand.
- Checked that each assignment deliverable for the design specification (service boundary, data/API design, invariants, promotion rule, concurrency/persistence, assumptions and trade-offs) has a section, and that each AC6 test scenario maps to a planned test.
- Final check: author review of the pull request.

---

## Prompt 4

**Date:** 2026-12-12

**Prompt:**

> I have reviewed the design document and most of the design looks good.
>
> Implement below suggestions
>
> I don't like the message 'Invalid learner ID', instead of '<learnerId> is not registered'
>
> Regarding error messages display and exception handling, I would like to have centralized location (like Outcome enum) which can give us all info and error messages at a centralized location. Don't make any design changes related to messages or flows already decided, just have a plan to add them at centralized location.
>
> Recheck the design document once again with my inputs and pdf attached after above changes, and prompt me if you find any discrepancies or open items I didn't consider or missed.
>
> Don't implement any of this design yet, as we are still reviewing and finalizing the design.

**AI response / summary:**

- Changed the non-numeric ID message to `<input> is not registered.` (for example `abc is not registered.`). Split out a missing ID as `Learner ID is required.`, a new message for the author to confirm.
- Rewrote section 9 as "Error handling, validation and message catalog". The `Outcome` enum (package `com.courseregistration.message`) holds every user-facing template, its type (success, info, error) and whether status follows. Status-block text sits as constants in the same package. Kept every already-decided message and flow unchanged.
- Added an exception-handling plan: expected cases never throw, the CLI catches unexpected exceptions and keeps running, and constructor misuse throws `IllegalArgumentException`.
- Recheck found and fixed one error in the doc: the concurrency test needed 20 eligible learners, but only 15 exist. It now uses 15 threads (5 enrolled, 3 waitlisted, 7 waitlist full).
- Raised open items for the author: "not found" and "not registered" wording overlap, new messages (missing ID, skip, unexpected error, help, goodbye), whether status follows a waitlist result, the missing rubric file named in the PDF, the record's "files or decisions informed" field, and where the limitations summary lives.
- Wrote no Java code.

**Decision:** Pending. Waiting on the author's answers to the open items.

**Verification:**

- Reread `docs/DESIGN.md` against every acceptance criterion, deliverable and candidate expectation in the PDF, and against the author's answers in prompts 2 to 4.
- Checked that no template in section 9 changed wording from section 5 other than the requested invalid-ID message.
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
