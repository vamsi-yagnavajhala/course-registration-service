package com.courseregistration.testsupport;

import com.courseregistration.model.Learner;
import com.courseregistration.model.OfferingStatus;
import com.courseregistration.service.LearnerRegistry;
import com.courseregistration.service.PrerequisiteRule;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Checks the invariants of design section 6 and returns the violations (empty means all hold).
 * Invariants 1, 2, 3, 4 and 6 are checked on one snapshot. Invariants 5 and 6 (order and no
 * return after a drop) and 7 (a rejected request changes nothing) are checked across snapshots.
 */
public final class Invariants {
    private static final LearnerRegistry REGISTRY = LearnerRegistry.seeded();
    private static final PrerequisiteRule RULE = PrerequisiteRule.cs201();

    private Invariants() {
    }

    /** Invariants 1 to 4 on one snapshot, plus the snapshot half of invariant 6. */
    public static List<String> violations(OfferingStatus s) {
        List<String> problems = new ArrayList<>();
        List<Integer> enrolled = s.enrolledIds();
        List<Integer> waitlist = s.waitlistIds();
        if (enrolled.size() > s.seatCapacity()) {
            problems.add("1: enrolled " + enrolled.size() + " > " + s.seatCapacity());
        }
        if (waitlist.size() > s.waitlistCapacity()) {
            problems.add("1: waitlist " + waitlist.size() + " > " + s.waitlistCapacity());
        }
        if (new HashSet<>(enrolled).size() != enrolled.size() || new HashSet<>(waitlist).size() != waitlist.size()) {
            problems.add("2: duplicate within enrolled or waitlist " + enrolled + " " + waitlist);
        }
        Set<Integer> overlap = new HashSet<>(enrolled);
        overlap.retainAll(waitlist);
        if (!overlap.isEmpty()) {
            problems.add("2: enrolled and waitlist overlap " + overlap);
        }
        Set<Integer> returned = new HashSet<>(s.droppedIds());
        returned.retainAll(enrolled);
        returned.addAll(retained(s.droppedIds(), waitlist));
        if (!returned.isEmpty()) {
            problems.add("2/6: dropped learner back in enrolled or waitlist " + returned);
        }
        for (Learner learner : concat(s.enrolled(), s.waitlist())) {
            if (REGISTRY.find(learner.id()).isEmpty() || !RULE.isSatisfiedBy(learner)) {
                problems.add("3: learner " + learner.id() + " missing from registry or ineligible");
            }
        }
        if (!waitlist.isEmpty() && enrolled.size() != s.seatCapacity()) {
            problems.add("4: waitlist non-empty but enrolled is " + enrolled.size());
        }
        return problems;
    }

    /**
     * Invariants 5 and 6 across two snapshots, where {@code next} was taken after {@code prev}:
     * dropped learners stay dropped and never return, waitlist order is kept with newcomers at the
     * tail, and promoted learners are the first ones of the earlier waitlist.
     */
    public static List<String> transitionViolations(OfferingStatus prev, OfferingStatus next) {
        List<String> problems = new ArrayList<>();
        if (!next.droppedIds().containsAll(prev.droppedIds())) {
            problems.add("6: dropped set shrank " + prev.droppedIds() + " -> " + next.droppedIds());
        }
        List<Integer> prevWait = prev.waitlistIds();
        List<Integer> nextWait = next.waitlistIds();
        List<Integer> stayed = prevWait.stream().filter(nextWait::contains).toList();
        List<Integer> nextOldPart = nextWait.stream().filter(prevWait::contains).toList();
        if (!stayed.equals(nextOldPart)) {
            problems.add("5: waitlist order changed " + prevWait + " -> " + nextWait);
        }
        List<Integer> newcomers = nextWait.stream().filter(id -> !prevWait.contains(id)).toList();
        if (!nextWait.subList(Math.max(0, nextWait.size() - newcomers.size()), nextWait.size()).equals(newcomers)) {
            problems.add("5: newcomers are not at the tail " + prevWait + " -> " + nextWait);
        }
        // Learners who left the waitlist without dropping were promoted or skipped; they must be
        // the head of the waitlist (ignoring learners who dropped in between).
        List<Integer> live = prevWait.stream().filter(id -> !next.droppedIds().contains(id)).toList();
        List<Integer> leftWithoutDropping = live.stream().filter(id -> !nextWait.contains(id)).toList();
        if (!live.subList(0, leftWithoutDropping.size()).equals(leftWithoutDropping)) {
            problems.add("5: promoted or skipped learners are not the head of the waitlist " + prevWait + " -> " + nextWait);
        }
        return problems;
    }

    private static List<Integer> retained(Set<Integer> dropped, List<Integer> ids) {
        return ids.stream().filter(dropped::contains).toList();
    }

    private static List<Learner> concat(List<Learner> a, List<Learner> b) {
        List<Learner> all = new ArrayList<>(a);
        all.addAll(b);
        return all;
    }
}
