package com.courseregistration.concurrency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.courseregistration.message.Outcome;
import com.courseregistration.model.OfferingStatus;
import com.courseregistration.model.RegistrationResult;
import com.courseregistration.service.RegistrationService;
import com.courseregistration.testsupport.Fixtures;
import com.courseregistration.testsupport.Invariants;
import com.courseregistration.testsupport.Race;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.RepeatedTest;

/** Design section 10.2: simultaneous drop and enroll threads, with a reader checking every snapshot. */
class MixedDropEnrollTest {
    private static final List<Integer> GROUP = List.of(6, 7, 8);

    @RepeatedTest(50)
    void simultaneousDropsAndEnrolls_dropAndPromoteAreAtomicFifoHoldsAndDroppedStayOut() throws Exception {
        RegistrationService service = Fixtures.service();
        Fixtures.enrollAll(service, 1, 8); // 1-5 enrolled, 6, 7, 8 waitlisted in that order
        assertEquals(List.of(1, 2, 3, 4, 5), service.status().enrolledIds());
        assertEquals(GROUP, service.status().waitlistIds());

        ConcurrentHashMap<Integer, RegistrationResult> drops = new ConcurrentHashMap<>();
        ConcurrentHashMap<Integer, RegistrationResult> reEnrolls = new ConcurrentHashMap<>();
        ConcurrentHashMap<Integer, RegistrationResult> newcomers = new ConcurrentHashMap<>();
        List<String> problems = new CopyOnWriteArrayList<>(); // findings from the reader thread

        List<Runnable> workers = new ArrayList<>();
        for (int id : new int[] {1, 2, 3}) {
            workers.add(() -> drops.put(id, service.drop(id)));
            workers.add(() -> reEnrolls.put(id, service.enroll(id)));
        }
        for (int id : new int[] {9, 10, 16}) {
            workers.add(() -> newcomers.put(id, service.enroll(id)));
        }

        OfferingStatus[] previous = new OfferingStatus[1]; // only the single reader thread touches this
        Runnable reader = () -> {
            OfferingStatus snapshot = service.status();
            problems.addAll(Invariants.violations(snapshot)); // includes: no free seat while someone waits
            if (previous[0] != null) {
                problems.addAll(Invariants.transitionViolations(previous[0], snapshot));
            }
            previous[0] = snapshot;
            problems.addAll(prefixSuffixViolations(snapshot));
        };

        List<String> errors = Race.run(workers, reader);
        assertEquals(List.of(), errors);
        assertEquals(List.of(), problems, "problems seen by the reader on a snapshot");

        // atomic drop + promote: each drop carries exactly one ENROLLED follow-up
        assertEquals(Set.of(1, 2, 3), drops.keySet());
        List<Integer> promoted = new ArrayList<>();
        for (RegistrationResult drop : drops.values()) {
            assertEquals(Outcome.DROPPED, drop.outcome());
            assertEquals(1, drop.followUps().size(), "follow-ups of " + drop.message());
            assertEquals(Outcome.ENROLLED, drop.followUps().get(0).outcome());
            promoted.add(drop.followUps().get(0).learnerId());
        }
        promoted.sort(null);
        assertEquals(GROUP, promoted, "the promotion follow-ups name exactly 6, 7 and 8, each once");

        // FIFO, by final state and per-snapshot property (not by the order threads recorded results)
        OfferingStatus end = service.status();
        assertEquals(List.of(4, 5, 6, 7, 8), end.enrolledIds());
        assertEquals(List.of(), prefixSuffixViolations(end));

        // no dropped learner re-enrolled
        assertEquals(Set.of(1, 2, 3), end.droppedIds());
        for (int id : new int[] {1, 2, 3}) {
            assertTrue(!end.enrolledIds().contains(id) && !end.waitlistIds().contains(id));
            Outcome outcome = reEnrolls.get(id).outcome();
            assertTrue(outcome == Outcome.ALREADY_ENROLLED || outcome == Outcome.PREVIOUSLY_DROPPED,
                    "re-enroll of " + id + " gave " + outcome);
        }

        // newcomers: 9 and 10 are never promoted; 16 is ineligible
        assertTrue(Set.of(9, 10).containsAll(end.waitlistIds()), "waitlist " + end.waitlistIds());
        for (int id : new int[] {9, 10}) {
            Outcome outcome = newcomers.get(id).outcome();
            assertTrue(outcome == Outcome.WAITLISTED || outcome == Outcome.WAITLIST_FULL, "enroll " + id + " gave " + outcome);
            assertEquals(outcome == Outcome.WAITLISTED, end.waitlistIds().contains(id));
        }
        assertEquals(Outcome.PREREQUISITE_NOT_MET, newcomers.get(16).outcome());

        assertEquals(List.of(), Invariants.violations(end), "invariants 1-4, 6");
    }

    /** The enrolled members of {6, 7, 8} must be a prefix of [6, 7, 8] and the waitlisted ones the matching suffix. */
    private static List<String> prefixSuffixViolations(OfferingStatus s) {
        List<Integer> enrolledPart = s.enrolledIds().stream().filter(GROUP::contains).toList();
        List<Integer> waitlistPart = s.waitlistIds().stream().filter(GROUP::contains).toList();
        int k = enrolledPart.size();
        List<String> problems = new ArrayList<>();
        if (!enrolledPart.equals(GROUP.subList(0, k)) || !waitlistPart.equals(GROUP.subList(k, GROUP.size()))) {
            problems.add("FIFO prefix/suffix broken: enrolled " + s.enrolledIds() + " waitlist " + s.waitlistIds());
        }
        return problems;
    }
}
