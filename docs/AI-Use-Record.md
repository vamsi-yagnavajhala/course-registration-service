# AI Use Record

Project: **course-registration-service**, a Java service that supports enrollment, dropping, and FIFO waitlist promotion.

This file records how AI assistance (Claude) was used on this project. Each entry gives:

- the prompt used,
- the relevant AI response or a summary of it,
- the files or decisions it informed,
- whether each suggestion was **accepted**, **edited**, or **rejected**, and what changed,
- how the resulting work was verified (tests run, manual checks, or review).

Recording starts from the prompt that followed the request to keep this record (12 Dec 2026). Earlier prompts are not included.

## Summary

| # | Date | Prompt (short) | Decision | Verification |
|---|------|----------------|----------|--------------|
| 1 | 2026-12-12 | Use the public GitHub repo for the project | Pending review | PR review of `docs/AI-Use-Record.md` |
| 2 | 2026-12-12 | Generate a design doc from the assignment and my design decisions | Edited | Author reviewed the gap list and outline (see prompt 3) |
| 3 | 2026-12-12 | Answers to the gap questions and outline changes | Edited | Author reviewed `docs/DESIGN.md` (see prompt 4) |
| 4 | 2026-12-12 | Change invalid-ID message, centralize messages, recheck design | Edited | Author answered the open items (see prompt 5) |
| 5 | 2026-12-12 | Answers to the recheck open items | Accepted | Author reviewed `docs/DESIGN.md` (see prompt 6) |
| 6 | 2026-12-12 | Change skip, not-enrolled and unexpected-error outcomes | Accepted | Author reviewed `docs/DESIGN.md` (see prompt 7) |
| 7 | 2026-12-12 | Rename outcome, expand concurrency tests | Edited | Author rewrote the 10.2 FIFO assertion by hand (see prompt 8) |
| 8 | 2026-12-12 | Record the manual 10.2 edit, final review, lock design | Accepted (design locked) | Full reread of `docs/DESIGN.md`; author lock decision |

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

**Files / decisions informed:**

- Files: `docs/AI-Use-Record.md` (created).
- Decisions: the record lives in the project repo under `docs/`, one section per prompt.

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

**Files / decisions informed:**

- Files: none changed apart from this record. No design doc yet.
- Decisions: gap list (skip policy, prerequisite, registry data, messages, CLI shape, concurrency, Java version) and the proposed outline for `docs/DESIGN.md`.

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

**Files / decisions informed:**

- Files: `docs/DESIGN.md` (created).
- Decisions: all 12 design sections, message format `Learner <id> (<name>)`, status printed after successful results, registry table moved to `docs/LEARNER-REGISTRY.md`.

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

**Files / decisions informed:**

- Files: `docs/DESIGN.md` (sections 4, 5, 9, 10 changed).
- Decisions: central `Outcome` message catalog, exception-handling plan, invalid-ID message, concurrency test corrected to 15 learners.

**Decision:** Edited. The author changed the unregistered-ID wording to cover out-of-range numbers too, asked when `Something went wrong` appears, confirmed the other new messages and status after waitlisting, dropped the rubric, and asked for a files/decisions field in this record. See prompt 5.

**Verification:**

- Reread `docs/DESIGN.md` against every acceptance criterion, deliverable and candidate expectation in the PDF, and against the author's answers in prompts 2 to 4.
- Checked that no template in section 9 changed wording from section 5 other than the requested invalid-ID message.
- Final check: author review of the pull request.

---

## Prompt 5

**Date:** 2026-12-12

**Prompt:**

> 1. Yes, lets update the message to state Cleary <learnerId> is not registered as learner.
> 2. Clarify when Something went wrong will be displayed, rest 2 are ok.
> 3. Yes, successful waitlisting is also an enroll in this scenario.
> 4. Ignore the Rubric score for this project.
> 5. Yes
> 6. Section 12 is enough, README should have a reference to DESIGN doc when we are finally done with DESIGN
> 7. I will merge everything as a single PR at the end after coding and testing is completed.
>
> Don't implement any of this design yet, as we are still reviewing and finalizing the design.

**AI response / summary:**

- Merged `NOT_FOUND` and `INVALID_LEARNER_ID` into one outcome, `NOT_REGISTERED`, with the message `<input> is not registered as a learner.` It covers both an ID outside the registry and input that is not a whole number.
- Explained in section 9 that `Something went wrong` appears only when a coding bug throws an unplanned exception, never for any rule or input case.
- Stated in section 5 that a successful waitlisting counts as a successful enroll, so status is printed after it.
- Added a "Files / decisions informed" field to every entry in this record and to the template.
- Noted that the README will link to the design doc once it is final. Left the rubric out. Kept everything on one PR for the final merge.
- Wrote no Java code.

**Files / decisions informed:**

- Files: `docs/DESIGN.md` (sections 5, 9, 10, 11), `docs/AI-Use-Record.md` (new field on all entries).
- Decisions: single `NOT_REGISTERED` outcome, when `UNEXPECTED_ERROR` is shown, status after waitlisting, one PR merged at the end.

**Decision:** Accepted. The author's next review asked for further changes to other outcomes only (see prompt 6).

**Verification:**

- Searched `docs/DESIGN.md` to confirm no "not found" or old "is not registered." wording remains.
- Checked that the catalog in section 9 and the tables in section 5 use the same text.
- Final check: author review of the pull request.

---

## Prompt 6

**Date:** 2026-12-12

**Prompt:**

> I reviewed the design and it needs below changes
> SKIPPED_INELIGIBLE - Message should be updated as Learner %d (%s) is neither enrolled nor waitlisted: prerequisite not met. The status should be no and it should not be treated as a drop, because ineligible learner can become eligible later by completing CS101 and CS102.
>
> NOT_REGISTERED_IN_COURSE - update this to NOT_ENROLLED_NOR_WAITLISTED
>
> UNEXPECTED_ERROR should not display any internal details and should display a generic message for CLI, technical internal details should be only in diagnostics
>
> Don't implement any of this design yet, as we are still reviewing and finalizing the design.

**AI response / summary:**

- Updated the `SKIPPED_INELIGIBLE` template to the author's wording, kept status at "no", and stated in A9 and section 7 that a skipped learner is not added to the dropped set and may enroll later once eligible.
- Renamed `NOT_REGISTERED_IN_COURSE` to `NOT_ENROLLED_NOR_WAITLISTED`. The message text is unchanged.
- Changed `UNEXPECTED_ERROR` to the generic `Something went wrong. Please try again.` Exception details go only to a diagnostics log (`logs/course-registration.log`, via the JDK's `java.util.logging`), never to the CLI.
- Added planned tests for the skip outcome and for the unexpected-error path.
- Wrote no Java code.

**Files / decisions informed:**

- Files: `docs/DESIGN.md` (sections 2, 7, 9, 10).
- Decisions: skip is not a drop; outcome renamed; generic CLI error with a diagnostics log file.

**Decision:** Accepted. The author's next review renamed the outcome again and asked for more tests (see prompt 7).

**Verification:**

- Searched `docs/DESIGN.md` to confirm the old outcome name and old skip wording no longer appear.
- Checked that no CLI-facing template includes exception details.
- Final check: author review of the pull request.

---

## Prompt 7

**Date:** 2026-12-12

**Prompt:**

> Design needs below changes
>
> Section 9 updates
>
> Update NOT_ENROLLED_NOR_WAITLISTED to NOT_ENROLLED_OR_WAITLISTED Update "otherwise not registered in the course" to otherwise not enrolled or waitlisted"
>
> Expand test case scenarios to include below:
>
> Update the parallel "enroll" test to 20 threads (IDs 1..20, covering eligible, ineligible, and duplicate submissions) synchronized with "CountDownLatch", asserting 5 enrolled, 3 waitlisted, 12 rejected, and invariants 1–7.
>
> Add a mixed concurrency test executing simultaneous "drop" and "enroll' threads under "CountDownLatch", verifying atomic "drop" + "promote", FIFO promotion order, no dropped learner re-enrolled, and invariants 1–7 after completion.

**AI response / summary:**

- Renamed the outcome to `NOT_ENROLLED_OR_WAITLISTED` and updated the drop check order text.
- Added section 10.1, the parallel enroll test. 20 threads (IDs 1 to 20) start together on a `CountDownLatch`, and each submits its ID twice, which covers duplicates while keeping 20 threads. It asserts 5 enrolled, 3 waitlisted and 12 rejected learners, plus exact result counts and invariants 1 to 7.
- Added section 10.2, the mixed drop and enroll test. It uses drops of 1 to 3, racing re-enrolls of 1 to 3, enrolls of 9, 10 and 16, and a status reader that checks invariants on every snapshot. It asserts atomic drop and promote, FIFO promotion of 6, 7 and 8, no re-enrolled dropped learner, and invariants 1 to 7.
- Proposed running both tests 50 times each, and a latch timeout so a deadlock fails instead of hangs.
- Wrote no Java code.

**Files / decisions informed:**

- Files: `docs/DESIGN.md` (sections 8, 9, 10).
- Decisions: duplicates are covered by a second request from each thread. "12 rejected" counts learners, not requests.

**Decision:** Edited. The author accepted the rename and both tests, but rewrote the "FIFO promotion order" assertion in section 10.2 by hand (commit `4d1ef82`). The AI version asserted that promotions happen in the order the drops completed. The author's version asserts that the final enrolled order is 4, 5, 6, 7, 8, that the promotions name exactly 6, 7 and 8 once each, and that on every reader snapshot the enrolled members of {6, 7, 8} are a prefix of [6, 7, 8] with the waitlisted members as the matching suffix. See prompt 8.

**Verification:**

- Worked through the expected counts by hand. With 15 eligible learners, 5 take seats and 3 take waitlist slots, which leaves 12 rejected (5 ineligible + 7 waitlist full). The 40 results add up (5+3+5+3+10+14).
- Checked that the mixed test's deterministic asserts hold for every interleaving: only 3 seats open, and 6, 7 and 8 sit ahead of any newcomer.
- Final check: author review of the pull request.

---

## Prompt 8

**Date:** 2026-12-12

**Prompt:**

> I made a manual update to the design file under Section 10.2 .
>
> Old:
> FIFO promotion order: learners 6, 7 and 8 are enrolled, in that order, and the promotion lines name 6, 7 and 8 in the order the drops completed. Learners 9 and 10 are never promoted, because 3 drops free exactly the 3 seats that 6, 7 and 8 take.
>
> New:
>
> FIFO promotion order: the final status() lists enrolled learners as 4, 5, 6, 7, 8, in that order. Across the 3 drop results, the promotion lines name exactly 6, 7 and 8, each once. On every reader snapshot, the enrolled members of {6, 7, 8} are a prefix of [6, 7, 8] and the waitlisted members are the matching suffix. Learners 9 and 10 are never promoted, because 3 drops free exactly the 3 seats that 6, 7 and 8 take.
>
> Make a note of this manual change in AI usage, Review the design doc one time and we can lock the design.
>
> Don't start the coding effort yet, I will give you a separate prompt for coding

**Manual change by the author (not AI):** commit `4d1ef82` ("Update DESIGN.md"), one line in section 10.2, as quoted above. Reason: the AI's assertion tied promotion order to drop completion order. The author's version checks FIFO by state (final order, and a prefix/suffix property on every snapshot), which is a stronger and more checkable test.

**AI response / summary:**

- Pulled the author's commit and checked the new assertion. Walking through the interleavings by hand, it holds: each drop moves the waitlist head into the enrolled set, so the enrolled part of [6, 7, 8] always grows from the front.
- Final review of the whole document. Fixes made:
  - Removed the "FIFO promotion order:" label that appeared twice in the author's edit.
  - Changed `RegistrationResult.extraMessages` (a list of strings) to `followUps` (a list of `RegistrationResult` with outcome and learner ID). This lets the 10.2 test check promoted learner IDs without parsing message text. To match, "promotion lines" in 10.2 now reads "promotion follow-ups". The meaning of the author's sentence is unchanged.
  - Split a misplaced sentence about state safety into its own bullet in section 9, and fixed the alignment of the component diagram.
- Marked the design **locked** at the top of `docs/DESIGN.md`. Added a Documentation section to `README.md` linking the design doc and this record, as the author asked once the design was final.
- Wrote no Java code.

**Files / decisions informed:**

- Files: `docs/DESIGN.md` (status line, sections 3, 4, 9, 10.2), `README.md` (Documentation links), `docs/AI-Use-Record.md`.
- Decisions: design locked; FIFO checked by state, not by timing; drop results carry structured follow-ups.

**Decision:** Accepted. The author asked for the design to be locked after this review.

**Verification:**

- Reread `docs/DESIGN.md` end to end against the PDF's design-spec deliverables and acceptance criteria, and against the author's answers in prompts 2 to 8.
- Rechecked the arithmetic in 10.1 (5 + 3 + 12 = 20 learners; 40 results) and the deterministic asserts in 10.2.
- Searched for leftover names (`extraMessages`, `NOT_ENROLLED_NOR`, `not found`). None remain.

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

**Files / decisions informed:**

- (files created or changed, and design decisions made)

**Decision:** Accepted / Edited / Rejected. (What was changed, and why.)

**Verification:**

- (tests run, for example `mvn test` and its result)
- (manual checks)
- (code review notes)
```
