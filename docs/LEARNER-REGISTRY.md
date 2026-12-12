# Learner Registry (test data)

The CLI seeds this fixed, global registry in code at start-up (`LearnerRegistry.seeded()`). It does not change while the program runs. Use it to pick eligible and ineligible learner IDs when testing the CS201 service.

- Learner IDs are the integers 1 to 20.
- The learner name is `learner_<id>`.
- Courses completed are fixed values.
- **Prerequisite for CS201:** both CS101 and CS102.

| Learner ID | Learner name | Courses completed | Meets CS201 prerequisite? |
|-----------:|--------------|-------------------|---------------------------|
| 1 | learner_1 | CS101, CS102 | Yes |
| 2 | learner_2 | CS101, CS102 | Yes |
| 3 | learner_3 | CS101, CS102 | Yes |
| 4 | learner_4 | CS101, CS102 | Yes |
| 5 | learner_5 | CS101, CS102 | Yes |
| 6 | learner_6 | CS101, CS102 | Yes |
| 7 | learner_7 | CS101, CS102 | Yes |
| 8 | learner_8 | CS101, CS102 | Yes |
| 9 | learner_9 | CS101, CS102 | Yes |
| 10 | learner_10 | CS101, CS102 | Yes |
| 11 | learner_11 | CS101, CS102 | Yes |
| 12 | learner_12 | CS101, CS102 | Yes |
| 13 | learner_13 | CS101, CS102 | Yes |
| 14 | learner_14 | CS101, CS102 | Yes |
| 15 | learner_15 | CS101, CS102 | Yes |
| 16 | learner_16 | CS101 | No (missing CS102) |
| 17 | learner_17 | CS101 | No (missing CS102) |
| 18 | learner_18 | CS102 | No (missing CS101) |
| 19 | learner_19 | CS102 | No (missing CS101) |
| 20 | learner_20 | none | No (missing both) |

15 of the 20 learners have both courses.

## Handy test cases

- **Eligible:** IDs 1 to 15. The first 5 to enroll get seats, the next 3 are waitlisted, the 9th is turned away because the waitlist is full.
- **Ineligible:** IDs 16 to 20. They are told the prerequisite rule and are neither enrolled nor waitlisted.
- **Not registered:** any other ID, such as `0`, `21` or `abc`.
