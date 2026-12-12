# Design: Course Waitlist Service (CS201)

Status: **locked and implemented** (design locked 2026-12-12 after author review).

## 1. Overview and scope

This service handles one slice of course registration for a single course offering, **CS201**:

- **enroll** a learner when a seat is free, or put them on the waitlist when the course is full;
- **drop** an enrolled or waitlisted learner;
- **promote** the earliest eligible waitlisted learner when an enrolled learner drops (FIFO).

The assignment ships no starter project, so this is the "minimal CLI fallback": a Java 17 command-line program, built with Maven and tested with JUnit 5, with all state kept in memory.

**In scope:** one offering, enroll, drop, FIFO promotion, prerequisite check, clear results for invalid and duplicate requests, focused tests.

**Out of scope** (per the assignment): frontend, course catalog, multiple offerings or terms, payments, identity integration, a database or any persistence, deployment, and a configurable policy engine.

## 2. Assumptions and policies

| # | Assumption / policy |
|---|---------------------|
| A1 | Learners are pre-registered in a fixed, global learner registry. Each has a unique integer `learnerId` (1 to 20), a name `learner_<id>`, and a set of completed courses. The registry does not change while the program runs. |
| A2 | **Prerequisite rule:** a learner may take CS201 only if they have completed **both CS101 and CS102**. |
| A3 | Prerequisite is checked when the learner asks to enroll. A learner who fails it is told the rule and is **neither enrolled nor waitlisted**. |
| A4 | **Capacity:** 5 enrolled seats, 3 waitlist slots. These are fixed constants, not configuration. |
| A5 | A learner holds at most one place: enrolled **or** waitlisted, never both, and never twice in either. |
| A6 | A learner who drops (from enrolled or from the waitlist) **cannot enroll or rejoin the waitlist again**. |
| A7 | A learner turned away because the waitlist was full is not recorded anywhere. They may try again later if a slot opens. |
| A8 | **Promotion:** when an enrolled learner drops, the learner at the head of the waitlist is enrolled (FIFO). Dropping a waitlisted learner frees a waitlist slot and does not promote anyone. |
| A9 | **Ineligible learner at the head of the waitlist (skip policy):** eligibility is re-checked at promotion. A learner who no longer meets the prerequisite is **skipped and removed** from the waitlist, and the next learner is checked. A skipped learner is **not treated as a drop**: they are not added to the dropped set, so they can enroll again later once they have completed CS101 and CS102. Under A1 to A3 this cannot happen in the running program, because ineligible learners never reach the waitlist and the registry is fixed. The rule is kept as a safeguard and is exercised only by a test (see section 10). |
| A10 | The CLI runs as one interactive session. All state is lost when it exits. |

The learner registry data (which learners have which courses) is listed in a separate file, `docs/LEARNER-REGISTRY.md`, linked from the README. It is added during implementation.

## 3. Service boundary and components

```
 stdin/stdout
     |
 +---v------------+     +----------------------+     +-----------------+
 | RegistrationCli | --> | RegistrationService  | --> | LearnerRegistry |
 | (parse, print)  |     | (rules, state)       |     | (seeded, fixed) |
 +-----------------+     +----------------------+     +-----------------+
                               |   uses
                               v
                         PrerequisiteRule
```

- **`Main`** builds the `LearnerRegistry`, the `RegistrationService` for CS201 and the `RegistrationCli`, then starts the CLI loop. **The learner registry is seeded inside the CLI program at start-up**: it holds the 20 learners described in `docs/LEARNER-REGISTRY.md`, created in code. Nothing is read from files or a database.
- **`RegistrationCli`** shows the help text when it starts, then reads one command per line until `exit`, calls the service, and prints the result message. After every successful enroll or drop it also prints the current status. It holds no business rules.
- **`RegistrationService`** is the service boundary. It owns the offering's state and applies every rule in section 2. It returns a result object and never prints.
- **`LearnerRegistry`** is a read-only lookup of learners by ID.
- **`PrerequisiteRule`** answers "does this learner meet the prerequisite?" (CS101 and CS102). It is one small class, not a policy engine. The service takes it in its constructor so a test can swap in a different rule to exercise A9.

Suggested package layout: `com.courseregistration.cli`, `com.courseregistration.service`, `com.courseregistration.model`, `com.courseregistration.message` (the central `Outcome` message catalog, section 9).

## 4. Data model

| Type | Fields | Notes |
|------|--------|-------|
| `Learner` | `int id`, `String name`, `Set<String> completedCourses` | Immutable record. |
| `CourseOffering` | `String courseCode` ("CS201"), `int seatCapacity` (5), `int waitlistCapacity` (3) | Immutable. |
| Offering state, inside `RegistrationService` | `LinkedHashSet<Integer> enrolled` | Enrollment order kept for display. |
| | `LinkedHashSet<Integer> waitlist` | Insertion order is the FIFO order. Gives O(1) "contains", O(1) removal from the middle (a waitlisted learner dropping), and the head via the iterator. |
| | `Set<Integer> dropped` | Learners who have dropped. Blocks re-enrollment (A6). |
| `RegistrationResult` | `Outcome outcome`, `int learnerId` (when known), `String message`, `List<RegistrationResult> followUps` | `message` is built from the outcome's template (section 9). `followUps` holds the promotion (`ENROLLED`) or skip (`SKIPPED_INELIGIBLE`) results produced by a drop, so tests can check which learner was promoted without parsing text. |
| `Outcome` (enum) | One constant per result, each carrying its message template, its type (success, info or error) and whether status is printed after it | The single central place for every user-facing message. Full list in section 9. Tests assert on the outcome and the message. |

A learner's place is derived from the three sets: in `enrolled`, in `waitlist`, in `dropped`, or in none of them.

## 5. Operations and API

### Service methods

```java
RegistrationResult enroll(int learnerId);
RegistrationResult drop(int learnerId);
OfferingStatus status();          // read-only snapshot
// private: List<String> promote(); called only by drop()
```

### CLI commands

| Command | Action |
|---------|--------|
| `enroll <learnerId>` | Enroll or waitlist the learner. |
| `drop <learnerId>` | Drop the learner, then promote if a seat opened. |
| `status` | Print the current status. |
| `help` | List commands. |
| `exit` | End the session. |

### Messages

Every message ends with a period. In messages a learner appears as `Learner <id> (<name>)`, for example `Learner 3 (learner_3)`. In the status block (below) each learner is listed as `Learner ID: <id> (Name: <name>)`, for example `Learner ID: 3 (Name: learner_3)`.

**enroll**

| Situation | Message | State change |
|-----------|---------|--------------|
| Seat free, eligible | `Learner 3 (learner_3) is enrolled.` | Added to `enrolled` |
| Course full, waitlist slot free, eligible | `Learner 7 (learner_7) is added to the waitlist (position 2).` | Appended to `waitlist` |
| Course and waitlist full | `Waitlist is full. Learner 9 (learner_9) is not enrolled or waitlisted.` | None |
| Fails prerequisite | `Learner 18 (learner_18) does not meet the prerequisite (CS101 and CS102).` | None |
| Already enrolled | `Learner 3 (learner_3) is already enrolled.` | None |
| Already waitlisted | `Learner 7 (learner_7) is already on the waitlist.` | None |
| Dropped earlier | `Learner 3 (learner_3) dropped earlier and cannot re-enroll.` | None |
| ID not in registry (for example `25`) | `25 is not registered as a learner.` | None |
| ID not a whole number (for example `abc`) | `abc is not registered as a learner.` | None |
| ID missing (`enroll` alone) | `Learner ID is required.` | None |

**drop**

| Situation | Message(s) | State change |
|-----------|------------|--------------|
| Enrolled, waitlist empty | `Learner 3 (learner_3) is dropped.` | Moved from `enrolled` to `dropped` |
| Enrolled, waitlist has an eligible learner | `Learner 3 (learner_3) is dropped.` then, on the next line, `Learner 6 (learner_6) is enrolled.` | As above, and the head of `waitlist` moves to `enrolled` |
| Waitlisted | `Learner 7 (learner_7) is dropped.` | Moved from `waitlist` to `dropped`, no promotion |
| Already dropped | `Learner 3 (learner_3) has already dropped.` | None |
| In registry but neither enrolled nor waitlisted | `Learner 4 (learner_4) is not enrolled or waitlisted.` | None |
| ID not in registry or not a whole number / missing | `25 is not registered as a learner.` / `Learner ID is required.` | None |

The word "promoted" is not printed. A promoted learner is reported with the normal "is enrolled." line.

**Status** (printed after each successful enroll or drop, and by `status`):

```
CS201 status:
Enrolled (5/5): Learner ID: 1 (Name: learner_1), Learner ID: 2 (Name: learner_2), Learner ID: 4 (Name: learner_4), Learner ID: 5 (Name: learner_5), Learner ID: 6 (Name: learner_6).
Waitlist (1/3): Learner ID: 7 (Name: learner_7).
```

"Successful" means the outcome is `ENROLLED`, `WAITLISTED` or `DROPPED`. A successful waitlisting counts as a successful enroll. Rejected requests print only their message.

## 6. Invariants

These hold after every operation, and tests check them:

1. `|enrolled| <= 5` and `|waitlist| <= 3`.
2. `enrolled`, `waitlist` and `dropped` are pairwise disjoint. A learner has at most one place.
3. Every learner in `enrolled` or `waitlist` exists in the registry and met the prerequisite when admitted.
4. If `waitlist` is non-empty, then `|enrolled| == 5`. A seat never stays empty while someone eligible is waiting.
5. Waitlist order is the order learners joined. Promotion always takes the oldest eligible entry.
6. A learner in `dropped` never re-enters `enrolled` or `waitlist`.
7. A rejected request (any outcome other than `ENROLLED`, `WAITLISTED`, `DROPPED`) changes no state.

## 7. Waitlist promotion rule

`promote()` runs inside `drop()` only when the dropped learner was enrolled:

```
while enrolled.size < seatCapacity and waitlist not empty:
    head = waitlist.removeFirst()
    if prerequisiteRule.isSatisfiedBy(head):
        enrolled.add(head)          -> message "Learner <id> (<name>) is enrolled."
    else:                           // A9, test-only path
        (head is NOT added to dropped; they did not drop and may enroll again once eligible)
                                    -> message "Learner <id> (<name>) is neither enrolled nor waitlisted: prerequisite not met."
```

At most one seat opens per drop, so at most one learner is enrolled per call. More than one learner is removed only if some are skipped.

**Example sequence** (all learners eligible):

| Step | Command | Output | Enrolled | Waitlist |
|------|---------|--------|----------|----------|
| 1 | `enroll 1` … `enroll 5` | `Learner n (learner_n) is enrolled.` | 1,2,3,4,5 | — |
| 2 | `enroll 6`, `enroll 7` | `… added to the waitlist (position 1)` / `(position 2)` | 1,2,3,4,5 | 6,7 |
| 3 | `drop 3` | `Learner 3 (learner_3) is dropped.` / `Learner 6 (learner_6) is enrolled.` | 1,2,4,5,6 | 7 |
| 4 | `enroll 3` | `Learner 3 (learner_3) dropped earlier and cannot re-enroll.` | unchanged | unchanged |
| 5 | `drop 7` | `Learner 7 (learner_7) is dropped.` | 1,2,4,5,6 | — |

## 8. Concurrency and persistence approach

- **Persistence:** none. State lives in memory for the life of the CLI session (A10), as the assignment allows.
- **Concurrency:** the CLI is single-threaded, so requests are naturally serialized. As a cheap safeguard, the public service methods (`enroll`, `drop`, `status`) are `synchronized` on the service instance. Each operation, including drop plus promote, is then atomic, and invariants 1 to 7 hold under concurrent calls. `status()` returns a copied snapshot so callers never see a partial update.
- Two concurrency tests check this (section 10): a parallel enroll test and a mixed drop-and-enroll test. A finer-grained locking scheme is not justified for one offering of 5 seats.

## 9. Error handling, validation and message catalog

### Validation

- The CLI parses input. Commands are case-insensitive, surrounding spaces are trimmed, and blank lines are ignored.
- An ID that is not a whole number is echoed back as `<input> is not registered as a learner.` (for example `abc is not registered as a learner.`), the same message as a number that is not in the registry. A missing ID gives `Learner ID is required.` An unknown command gives `Unknown command. Use: enroll <id>, drop <id>, status, help, exit.`
- The service validates the ID against the registry (`NOT_REGISTERED`) before any other check.
- **Enroll** checks run in this order, and the first failure wins: not registered, dropped earlier, already enrolled, already waitlisted, prerequisite, then capacity (seat, then waitlist slot, then waitlist full).
- **Drop** checks run in this order: not registered, already dropped, enrolled, waitlisted, otherwise not enrolled or waitlisted.

### Central message catalog (`Outcome` enum)

Every message the user can see, whether success, info or error, is defined in one place: the `Outcome` enum in `com.courseregistration.message`. Nothing else in the code holds message text. Each constant carries:

- `template`: the message text, with `%s`/`%d` placeholders for the learner ID, name or position;
- `type`: `SUCCESS`, `INFO` or `ERROR`;
- `showStatus`: whether the CLI prints the status block after it.

The service returns the outcome plus its arguments, and `RegistrationResult` formats the message from the template. The CLI uses the same enum for its own messages. Tests compare against the enum's templates, so changing a message's wording needs a change in one place only.

| Outcome | Type | Status? | Template (as decided in section 5) |
|---------|------|---------|-------------------------------------|
| `ENROLLED` | SUCCESS | yes | `Learner %d (%s) is enrolled.` (also used for promotion) |
| `WAITLISTED` | SUCCESS | yes | `Learner %d (%s) is added to the waitlist (position %d).` |
| `DROPPED` | SUCCESS | yes | `Learner %d (%s) is dropped.` |
| `SKIPPED_INELIGIBLE` | INFO | no | `Learner %d (%s) is neither enrolled nor waitlisted: prerequisite not met.` Printed after the drop line. Not a drop: the learner is not added to the dropped set. |
| `WAITLIST_FULL` | ERROR | no | `Waitlist is full. Learner %d (%s) is not enrolled or waitlisted.` |
| `PREREQUISITE_NOT_MET` | ERROR | no | `Learner %d (%s) does not meet the prerequisite (CS101 and CS102).` |
| `ALREADY_ENROLLED` | ERROR | no | `Learner %d (%s) is already enrolled.` |
| `ALREADY_WAITLISTED` | ERROR | no | `Learner %d (%s) is already on the waitlist.` |
| `PREVIOUSLY_DROPPED` | ERROR | no | `Learner %d (%s) dropped earlier and cannot re-enroll.` |
| `ALREADY_DROPPED` | ERROR | no | `Learner %d (%s) has already dropped.` |
| `NOT_ENROLLED_OR_WAITLISTED` | ERROR | no | `Learner %d (%s) is not enrolled or waitlisted.` |
| `NOT_REGISTERED` | ERROR | no | `%s is not registered as a learner.` (an ID outside the registry, or input that is not a whole number) |
| `MISSING_LEARNER_ID` | ERROR | no | `Learner ID is required.` |
| `UNKNOWN_COMMAND` | ERROR | no | `Unknown command. Use: enroll <id>, drop <id>, status, help, exit.` |
| `HELP` | INFO | no | `Commands: enroll <id>, drop <id>, status, help, exit.` |
| `GOODBYE` | INFO | no | `Goodbye.` |
| `UNEXPECTED_ERROR` | ERROR | no | `Something went wrong. Please try again.` (generic; no internal details) |

The status block lines (`CS201 status:`, `Enrolled (%d/%d): %s.`, `Waitlist (%d/%d): %s.`, `none`, and the learner label `Learner ID: %d (Name: %s)`) are also kept as constants in the same package, so all user-facing text stays in one place.

### Exception handling

- Expected cases never throw. The service returns a `RegistrationResult` for every rule in sections 2 and 5.
- **When `UNEXPECTED_ERROR` appears:** only when a bug throws an exception nobody planned for, such as a `NullPointerException` or `IllegalStateException` from a coding mistake. It never appears for any rule or input case in sections 2, 5 or this section, because each of those has its own outcome. A user following the rules should never see it. The CLI loop catches such an exception, prints only the generic `UNEXPECTED_ERROR` message, and keeps the session running. No exception message, class name or stack trace is shown on the CLI.
- **Diagnostics:** the technical details (exception type, message, stack trace, and the command that triggered it) are written with `java.util.logging` to a diagnostics log file, `logs/course-registration.log`, and never to the CLI output. `java.util.logging` is part of the JDK, so no extra dependency is needed. The `logs/` folder will be git-ignored.
- **Diagnostics are optional and best effort.** The `Diagnostics` class never throws: if the folder or file cannot be created or written, every exception is ignored and nothing is logged. The CLI treats `Diagnostics` as optional (it can be created without one), and ignores any failure while logging. A file system problem therefore can never make the CLI fail or print technical details.
- Service state is never left half-changed, because each operation runs all its checks before it changes any set.
- Programming errors, such as a `null` registry passed to a constructor, throw `IllegalArgumentException` at start-up. These are not user-facing.

## 10. Testing strategy

JUnit 5 tests, run with `mvn test`. Service tests build their own registry and service so each test starts clean.

| Assignment requirement (AC6) | Test(s) |
|------------------------------|---------|
| Available capacity | Eligible learner enrolls while seats remain. |
| Full capacity | 6th eligible learner is waitlisted at position 1. 9th is rejected with "Waitlist is full" and state is unchanged. |
| Duplicate requests | Re-enrolling an enrolled learner, and re-enrolling a waitlisted learner, create no duplicate and change nothing. |
| FIFO promotion | Waitlist 6, 7, 8. Dropping an enrolled learner enrolls 6, then 7 on the next drop. |
| Prerequisite failure | Learners with only CS101, only CS102, or neither are rejected and not waitlisted. |
| Invalid or repeated drops | Unregistered ID, non-numeric ID, missing ID, a learner never in the course, a second drop of the same learner: each gives its message and leaves state unchanged. |
| Message catalog | Each `Outcome` template ends with a period, and every message the CLI prints comes from an `Outcome` or a status constant. |
| Re-enroll after drop | A dropped enrolled learner, and a dropped waitlisted learner, cannot enroll again. |
| Waitlist reopens (A7) | A learner rejected for a full waitlist can join after a waitlisted learner drops. |
| Drop from waitlist | Removes the learner, no promotion, positions of later learners move up. |
| Skip policy (A9, test-only) | A test `PrerequisiteRule` marks the head of the waitlist ineligible after it joined. On drop, that learner is removed with the `SKIPPED_INELIGIBLE` message, is not in the dropped set, and the next one is enrolled. |
| Unexpected error | A service stub that throws makes the CLI print only `Something went wrong. Please try again.`, write the details to the diagnostics log, and keep reading commands. |
| Optional diagnostics | The CLI runs without a `Diagnostics` object, with one whose `log` throws, and with one whose log file cannot be created. `Diagnostics` never throws for an unusable path, a null path or a repeated close, and nothing reaches the console. |
| Invariants | A helper asserts invariants 1 to 7 after each step in the tests above. |
| Concurrency: parallel enroll | See 10.1. |
| Concurrency: mixed drop and enroll | See 10.2. |
| CLI | Scripted input (enroll, drop, status, bad input, exit) via an in-memory stream. The test checks the printed lines, including the help text at start-up, the status block labels, and status after success only. |

### 10.1 Parallel enroll test

- **Setup:** a fresh service. 20 threads, one per learner ID 1 to 20 (IDs 1 to 15 eligible, 16 to 20 ineligible). Each thread submits `enroll` for its ID **twice**, back to back, so every learner also sends a duplicate request.
- **Start:** every thread waits on a shared `CountDownLatch(1)` and all are released together. A second `CountDownLatch(20)` waits for all of them to finish (with a timeout, so a deadlock fails the test instead of hanging it).
- **Asserts, per learner:** exactly **5 enrolled**, **3 waitlisted** and **12 rejected** (the 5 ineligible learners, plus the 7 eligible learners who found the waitlist full). The enrolled and waitlisted learners all come from IDs 1 to 15.
- **Asserts, on the 40 results:** every duplicate got `ALREADY_ENROLLED`, `ALREADY_WAITLISTED`, or the same rejection as the first request, so duplicates create no records. Expected counts: 5 `ENROLLED`, 3 `WAITLISTED`, 5 `ALREADY_ENROLLED`, 3 `ALREADY_WAITLISTED`, 10 `PREREQUISITE_NOT_MET`, 14 `WAITLIST_FULL`.
- **Asserts:** invariants 1 to 7 hold on the final state.

### 10.2 Mixed drop and enroll test

- **Setup:** learners 1 to 5 enrolled, learners 6, 7 and 8 waitlisted, in that order. The course and the waitlist are both full.
- **Concurrent threads** (all released together by a `CountDownLatch(1)`, and all awaited with a `CountDownLatch` and a timeout):
  - `drop` 1, 2 and 3 (enrolled learners);
  - `enroll` 1, 2 and 3 again (each racing its own drop);
  - `enroll` 9 and 10 (eligible newcomers);
  - `enroll` 16 (ineligible);
  - one reader thread that calls `status()` in a loop and checks invariants 1 to 7 on every snapshot. This shows that no caller ever sees a drop without its promotion.
- **Asserts after completion:**
  - **Atomic drop and promote:** each of the 3 `DROPPED` results carries exactly one `ENROLLED` follow-up, and the reader never saw a free seat while the waitlist was non-empty.
  - **FIFO promotion order:** the final status() lists enrolled learners as 4, 5, 6, 7, 8, in that order. Across the 3 drop results, the promotion follow-ups name exactly 6, 7 and 8, each once. On every reader snapshot, the enrolled members of {6, 7, 8} are a prefix of [6, 7, 8] and the waitlisted members are the matching suffix. Learners 9 and 10 are never promoted, because 3 drops free exactly the 3 seats that 6, 7 and 8 take.
  - **No dropped learner re-enrolled:** 1, 2 and 3 are in the dropped set and in neither enrolled nor waitlist. Each re-enroll attempt got `ALREADY_ENROLLED` (it ran before the drop) or `PREVIOUSLY_DROPPED` (it ran after).
  - Final enrolled set is {4, 5, 6, 7, 8}. The waitlist holds only learners from {9, 10}, depending on whether each enroll ran before or after a slot opened. 16 was rejected with `PREREQUISITE_NOT_MET`.
  - Invariants 1 to 7 hold on the final state.
- Both concurrency tests run in a loop (for example 50 repetitions, each with a fresh service), to give more interleavings a chance to happen.

## 11. Build and run

Requirements: JDK 17+, Maven 3.8+.

```bash
mvn test                                   # run all tests
mvn package                                # build target/course-registration-service-<version>.jar
java -jar target/course-registration-service-<version>.jar   # start the interactive CLI
```

The CLI shows the help text when it starts, then the prompt.

Example session:

```
Commands: enroll <id>, drop <id>, status, help, exit.
> enroll 1
Learner 1 (learner_1) is enrolled.
CS201 status:
Enrolled (1/5): Learner ID: 1 (Name: learner_1).
Waitlist (0/3): none.
> enroll 18
Learner 18 (learner_18) does not meet the prerequisite (CS101 and CS102).
> exit
Goodbye.
```

The README will link to `docs/LEARNER-REGISTRY.md`, so a tester can pick eligible and ineligible IDs, and to this design doc once it is final.

## 12. Trade-offs, limitations and follow-up risks

- **In-memory only.** All state is lost on exit. That is acceptable for this prototype. A real service would need persistence, and transactions around drop plus promote.
- **Coarse locking.** `synchronized` on the whole service is simple and correct for one offering, but it would become a bottleneck across many offerings. Per-offering locks or database transactions would replace it.
- **Fixed registry and rule.** Learners, prerequisite and capacity are constants. Changing them needs a code change. That is deliberate, since the assignment rules out a policy engine.
- **Skip policy is effectively unreachable** in the running program (A9). Its only evidence is a test with an injected rule.
- **Dropping is permanent.** There is no way to undo an accidental drop. This follows the stated rules but may be strict for real use.
- **No waitlist notification.** A learner turned away because the waitlist was full is not remembered and must retry by hand.
- **No authentication.** Anyone at the CLI can enroll or drop any learner ID. Identity integration is out of scope.

  ## 12. Trade-offs, limitations and follow-up risks

- **In-memory only.** All state is lost on exit. That is acceptable for this prototype. A real service would need persistence, and transactions around drop plus promote.
- **Coarse locking.** `synchronized` on the whole service is simple and correct for one offering, but it would become a bottleneck across many offerings. Per-offering locks or database transactions would replace it.
- **Fixed registry and rule.** Learners, prerequisite and capacity are constants. Changing them needs a code change. That is deliberate, since the assignment rules out a policy engine.
- **Skip policy is effectively unreachable** in the running program (A9). Its only evidence is a test with an injected rule.
- **Dropping is permanent.** There is no way to undo an accidental drop. This follows the stated rules but may be strict for real use.
- **No waitlist notification.** A learner turned away because the waitlist was full is not remembered and must retry by hand.
- **No authentication.** Anyone at the CLI can enroll or drop any learner ID. Identity integration is out of scope.

Found during implementation:

- **Lenient ID parsing.** IDs are read with `Integer.parseInt`, so `007` and `+3` are accepted as learners 7 and 3. This is harmless, but stricter input checking would reject them.
- **Diagnostics can be lost silently.** Diagnostics are optional by design. If the log file cannot be created or written, the CLI keeps running, but the details of any unexpected error are lost and nothing tells the user or operator.
- **Two learner formats.** Action messages show `Learner 1 (learner_1)`, while the status block shows `Learner ID: 1 (Name: learner_1)`. This was a deliberate review decision, but scripts that read the output must handle both.
- **Not run on JDK 17.** The code is compiled with `--release 17`, which checks it against the Java 17 API, but it has only been built and run on JDK 21.
- **No line-coverage measurement.** All tests pass and every scenario in section 10 has tests, but no coverage tool (such as JaCoCo) was run, so untested branches are not measured.
