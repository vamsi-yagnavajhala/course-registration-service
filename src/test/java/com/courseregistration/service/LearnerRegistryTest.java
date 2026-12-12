package com.courseregistration.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.courseregistration.model.Learner;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LearnerRegistryTest {

    @Test
    void seededRegistryHasTwentyLearnersWithTheDocumentedCourses() {
        LearnerRegistry registry = LearnerRegistry.seeded();
        assertEquals(20, registry.all().size());
        for (int id = 1; id <= 20; id++) {
            Learner learner = registry.find(id).orElseThrow();
            assertEquals("learner_" + id, learner.name());
            Set<String> expected = id <= 15 ? Set.of("CS101", "CS102")
                    : id <= 17 ? Set.of("CS101")
                    : id <= 19 ? Set.of("CS102")
                    : Set.of();
            assertEquals(expected, learner.completedCourses(), "courses of learner " + id);
        }
        assertTrue(registry.find(0).isEmpty());
        assertTrue(registry.find(21).isEmpty());
    }

    @Test
    void atLeastFifteenLearnersMeetThePrerequisite() {
        PrerequisiteRule rule = PrerequisiteRule.cs201();
        long eligible = LearnerRegistry.seeded().all().stream().filter(rule::isSatisfiedBy).count();
        assertEquals(15, eligible);
    }
}
