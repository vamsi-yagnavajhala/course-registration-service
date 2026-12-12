package com.courseregistration.service;

import com.courseregistration.message.Outcome;
import com.courseregistration.model.CourseOffering;
import com.courseregistration.model.Learner;
import com.courseregistration.model.OfferingStatus;
import com.courseregistration.model.RegistrationResult;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Enroll, drop and FIFO promotion for one offering. Public methods are synchronized, so each
 * operation (including drop plus promote) is atomic (design section 8). Never prints.
 */
public class RegistrationService {
    private final CourseOffering offering;
    private final LearnerRegistry registry;
    private final PrerequisiteRule rule;

    private final LinkedHashSet<Integer> enrolled = new LinkedHashSet<>();
    private final LinkedHashSet<Integer> waitlist = new LinkedHashSet<>();
    private final Set<Integer> dropped = new LinkedHashSet<>();

    public RegistrationService(CourseOffering offering, LearnerRegistry registry, PrerequisiteRule rule) {
        if (offering == null || registry == null || rule == null) {
            throw new IllegalArgumentException("offering, registry and rule are required");
        }
        this.offering = offering;
        this.registry = registry;
        this.rule = rule;
    }

    public synchronized RegistrationResult enroll(int learnerId) {
        Optional<Learner> found = registry.find(learnerId);
        if (found.isEmpty()) {
            return notRegistered(learnerId);
        }
        Learner learner = found.get();
        if (dropped.contains(learnerId)) {
            return about(Outcome.PREVIOUSLY_DROPPED, learner);
        }
        if (enrolled.contains(learnerId)) {
            return about(Outcome.ALREADY_ENROLLED, learner);
        }
        if (waitlist.contains(learnerId)) {
            return about(Outcome.ALREADY_WAITLISTED, learner);
        }
        if (!rule.isSatisfiedBy(learner)) {
            return about(Outcome.PREREQUISITE_NOT_MET, learner);
        }
        if (enrolled.size() < offering.seatCapacity()) {
            enrolled.add(learnerId);
            return about(Outcome.ENROLLED, learner);
        }
        if (waitlist.size() < offering.waitlistCapacity()) {
            waitlist.add(learnerId);
            return RegistrationResult.of(Outcome.WAITLISTED, learnerId, learnerId, learner.name(), waitlist.size());
        }
        return about(Outcome.WAITLIST_FULL, learner);
    }

    public synchronized RegistrationResult drop(int learnerId) {
        Optional<Learner> found = registry.find(learnerId);
        if (found.isEmpty()) {
            return notRegistered(learnerId);
        }
        Learner learner = found.get();
        if (dropped.contains(learnerId)) {
            return about(Outcome.ALREADY_DROPPED, learner);
        }
        if (enrolled.remove(learnerId)) {
            dropped.add(learnerId);
            return about(Outcome.DROPPED, learner).withFollowUps(promote());
        }
        if (waitlist.remove(learnerId)) {
            dropped.add(learnerId);
            return about(Outcome.DROPPED, learner);
        }
        return about(Outcome.NOT_ENROLLED_OR_WAITLISTED, learner);
    }

    /** A copied snapshot, so callers never see a partial update. */
    public synchronized OfferingStatus status() {
        return new OfferingStatus(
                offering.courseCode(),
                offering.seatCapacity(),
                offering.waitlistCapacity(),
                learners(enrolled),
                learners(waitlist),
                dropped);
    }

    /** Called only by {@link #drop}. Enrolls the earliest eligible waitlisted learners (design section 7). */
    private List<RegistrationResult> promote() {
        List<RegistrationResult> followUps = new ArrayList<>();
        while (enrolled.size() < offering.seatCapacity() && !waitlist.isEmpty()) {
            Iterator<Integer> head = waitlist.iterator();
            int headId = head.next();
            head.remove();
            Learner learner = registry.find(headId).orElseThrow();
            if (rule.isSatisfiedBy(learner)) {
                enrolled.add(headId);
                followUps.add(about(Outcome.ENROLLED, learner));
            } else {
                // Skipped and removed, but not a drop: the learner may enroll again once eligible.
                followUps.add(about(Outcome.SKIPPED_INELIGIBLE, learner));
            }
        }
        return followUps;
    }

    private List<Learner> learners(Set<Integer> ids) {
        List<Learner> result = new ArrayList<>();
        for (int id : ids) {
            result.add(registry.find(id).orElseThrow());
        }
        return result;
    }

    private static RegistrationResult about(Outcome outcome, Learner learner) {
        return RegistrationResult.of(outcome, learner.id(), learner.id(), learner.name());
    }

    private static RegistrationResult notRegistered(int learnerId) {
        return RegistrationResult.of(Outcome.NOT_REGISTERED, 0, String.valueOf(learnerId));
    }
}
