package com.courseregistration.service;

import com.courseregistration.model.Learner;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Read-only lookup of learners by ID. */
public final class LearnerRegistry {
    private final Map<Integer, Learner> byId = new LinkedHashMap<>();

    public LearnerRegistry(Collection<Learner> learners) {
        if (learners == null) {
            throw new IllegalArgumentException("learners are required");
        }
        for (Learner learner : learners) {
            if (byId.put(learner.id(), learner) != null) {
                throw new IllegalArgumentException("duplicate learner id " + learner.id());
            }
        }
    }

    /**
     * The fixed registry of 20 learners (see docs/LEARNER-REGISTRY.md): IDs 1-15 completed CS101 and
     * CS102, 16-17 only CS101, 18-19 only CS102, 20 neither.
     */
    public static LearnerRegistry seeded() {
        java.util.List<Learner> learners = new java.util.ArrayList<>();
        for (int id = 1; id <= 20; id++) {
            Set<String> courses;
            if (id <= 15) {
                courses = Set.of("CS101", "CS102");
            } else if (id <= 17) {
                courses = Set.of("CS101");
            } else if (id <= 19) {
                courses = Set.of("CS102");
            } else {
                courses = Set.of();
            }
            learners.add(new Learner(id, "learner_" + id, courses));
        }
        return new LearnerRegistry(learners);
    }

    public Optional<Learner> find(int id) {
        return Optional.ofNullable(byId.get(id));
    }

    public Collection<Learner> all() {
        return java.util.Collections.unmodifiableCollection(byId.values());
    }
}
