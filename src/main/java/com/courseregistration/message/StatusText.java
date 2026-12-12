package com.courseregistration.message;

/** Fixed text used by the CLI for the status block and the prompt (design sections 5 and 9). */
public final class StatusText {
    public static final String PROMPT = "> ";
    public static final String HEADER = "%s status:";
    public static final String ENROLLED_LINE = "Enrolled (%d/%d): %s.";
    public static final String WAITLIST_LINE = "Waitlist (%d/%d): %s.";
    public static final String NONE = "none";
    public static final String LEARNER = "Learner ID: %d (Name: %s)";
    public static final String LIST_SEPARATOR = ", ";

    private StatusText() {
    }
}
