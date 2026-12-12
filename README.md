# course-registration-service
Course registration service which supports enrollment, dropping, and FIFO waitlist promotion

Enrollment, dropping and FIFO waitlist promotion for one course offering (CS201: 5 seats, 3 waitlist places, prerequisite CS101 and CS102). It is a Java command-line program with in-memory state only.

## Documentation

- [Design specification](docs/DESIGN.md)
- [Learner registry (test data)](docs/LEARNER-REGISTRY.md)
- [AI use record](docs/AI-Use-Record.md)

## Requirements

- JDK 17 or newer
- Maven 3.8 or newer

## Build, test and run

```bash
mvn test                      # run all tests
mvn package                   # build target/course-registration-service-1.0.0.jar (also runs the tests)
java -jar target/course-registration-service-1.0.0.jar   # start the interactive CLI
```

Commands (one per line; type `exit` to end the session, all state is lost on exit):

| Command | Action |
|---------|--------|
| `enroll <learnerId>` | Enroll the learner, or put them on the waitlist when the course is full |
| `drop <learnerId>` | Drop the learner; the earliest eligible waitlisted learner is enrolled if a seat opens |
| `status` | Show who is enrolled and waitlisted |
| `help` | List the commands |
| `exit` | End the session |

Learner IDs 1 to 20 are registered, see the [learner registry](docs/LEARNER-REGISTRY.md) for who meets the prerequisite.

The CLI shows the list of commands when it starts. Technical details of unexpected errors are written to `logs/course-registration.log` (not shown in the CLI, and ignored by git). Diagnostics are optional: if the log file cannot be created or written, the CLI still runs.

## Sample session

Typed commands are shown after the prompt. When input is piped in instead, the commands are not echoed, so the prompt and the reply appear on the same line.

```
Commands: enroll <id>, drop <id>, status, help, exit.
> enroll 1
Learner 1 (learner_1) is enrolled.
CS201 status:
Enrolled (1/5): Learner ID: 1 (Name: learner_1).
Waitlist (0/3): none.
> enroll 18
Learner 18 (learner_18) does not meet the prerequisite (CS101 and CS102).
> enroll abc
abc is not registered as a learner.
> drop 1
Learner 1 (learner_1) is dropped.
CS201 status:
Enrolled (0/5): none.
Waitlist (0/3): none.
> enroll 1
Learner 1 (learner_1) dropped earlier and cannot re-enroll.
> exit
Goodbye.
```
