package com.courseregistration.service;

import com.courseregistration.model.Learner;
import java.util.Set;

/** The prerequisite check. Not final so a test can inject a different rule (design A9). */
public class PrerequisiteRule {
    private final Set<String> required;

    public PrerequisiteRule(Set<String> required) {
        if (required == null) {
            throw new IllegalArgumentException("required courses are required");
        }
        this.required = Set.copyOf(required);
    }

    /** The CS201 rule: both CS101 and CS102. */
    public static PrerequisiteRule cs201() {
        return new PrerequisiteRule(Set.of("CS101", "CS102"));
    }

    public boolean isSatisfiedBy(Learner learner) {
        return learner.completedCourses().containsAll(required);
    }
}
