package com.courseregistration.message;

import static com.courseregistration.message.OutcomeType.ERROR;
import static com.courseregistration.message.OutcomeType.INFO;
import static com.courseregistration.message.OutcomeType.SUCCESS;

/**
 * Central catalog of every message the user can see (design section 9).
 * No other class holds message text.
 */
public enum Outcome {
    ENROLLED(SUCCESS, true, "Learner %d (%s) is enrolled."),
    WAITLISTED(SUCCESS, true, "Learner %d (%s) is added to the waitlist (position %d)."),
    DROPPED(SUCCESS, true, "Learner %d (%s) is dropped."),
    SKIPPED_INELIGIBLE(INFO, false, "Learner %d (%s) is neither enrolled nor waitlisted: prerequisite not met."),
    WAITLIST_FULL(ERROR, false, "Waitlist is full. Learner %d (%s) is not enrolled or waitlisted."),
    PREREQUISITE_NOT_MET(ERROR, false, "Learner %d (%s) does not meet the prerequisite (CS101 and CS102)."),
    ALREADY_ENROLLED(ERROR, false, "Learner %d (%s) is already enrolled."),
    ALREADY_WAITLISTED(ERROR, false, "Learner %d (%s) is already on the waitlist."),
    PREVIOUSLY_DROPPED(ERROR, false, "Learner %d (%s) dropped earlier and cannot re-enroll."),
    ALREADY_DROPPED(ERROR, false, "Learner %d (%s) has already dropped."),
    NOT_ENROLLED_OR_WAITLISTED(ERROR, false, "Learner %d (%s) is not enrolled or waitlisted."),
    NOT_REGISTERED(ERROR, false, "%s is not registered as a learner."),
    MISSING_LEARNER_ID(ERROR, false, "Learner ID is required."),
    UNKNOWN_COMMAND(ERROR, false, "Unknown command. Use: enroll <id>, drop <id>, status, help, exit."),
    HELP(INFO, false, "Commands: enroll <id>, drop <id>, status, help, exit."),
    GOODBYE(INFO, false, "Goodbye."),
    UNEXPECTED_ERROR(ERROR, false, "Something went wrong. Please try again.");

    private final OutcomeType type;
    private final boolean showStatus;
    private final String template;

    Outcome(OutcomeType type, boolean showStatus, String template) {
        this.type = type;
        this.showStatus = showStatus;
        this.template = template;
    }

    public OutcomeType type() {
        return type;
    }

    /** Whether the CLI prints the status block after this outcome. */
    public boolean showStatus() {
        return showStatus;
    }

    public String template() {
        return template;
    }

    /** Builds the user-facing message from the template. */
    public String format(Object... args) {
        return String.format(template, args);
    }
}
