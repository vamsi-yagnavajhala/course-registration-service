package com.courseregistration.model;

import java.util.Set;

/** A learner in the global registry. */
public record Learner(int id, String name, Set<String> completedCourses) {
    public Learner {
        completedCourses = Set.copyOf(completedCourses);
    }
}
