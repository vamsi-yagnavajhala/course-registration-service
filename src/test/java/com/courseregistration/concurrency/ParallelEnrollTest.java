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
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.RepeatedTest;

/** Design section 10.1: 20 threads enroll at once, each ID twice (eligible, ineligible and duplicates). */
class ParallelEnrollTest {
    private static final Pattern POSITION = Pattern.compile("\\(position (\\d+)\\)");

    @RepeatedTest(50)
    void twentyThreadsEnrollTogether_exactlyFiveEnrolledThreeWaitlistedTwelveRejected() throws Exception {
        RegistrationService service = Fixtures.service();
        ConcurrentLinkedQueue<RegistrationResult> results = new ConcurrentLinkedQueue<>();
        List<Runnable> workers = new ArrayList<>();
        for (int id = 1; id <= 20; id++) {
            final int learnerId = id;
            workers.add(() -> {
                results.add(service.enroll(learnerId)); // first request
                results.add(service.enroll(learnerId)); // duplicate request, back to back
            });
        }

        List<String> errors = Race.run(workers, null);
        assertEquals(List.of(), errors);

        OfferingStatus status = service.status();
        Set<Integer> enrolled = new HashSet<>(status.enrolledIds());
        Set<Integer> waitlisted = new HashSet<>(status.waitlistIds());
        Set<Integer> rejected = new HashSet<>();
        for (int id = 1; id <= 20; id++) {
            if (!enrolled.contains(id) && !waitlisted.contains(id)) {
                rejected.add(id);
            }
        }

        // exactly 5 enrolled, 3 waitlisted, 12 rejected, all placed learners eligible (IDs 1-15)
        assertEquals(5, enrolled.size());
        assertEquals(3, waitlisted.size());
        assertEquals(12, rejected.size());
        assertTrue(enrolled.stream().allMatch(id -> id <= 15), "enrolled " + enrolled);
        assertTrue(waitlisted.stream().allMatch(id -> id <= 15), "waitlisted " + waitlisted);
        assertTrue(rejected.containsAll(Set.of(16, 17, 18, 19, 20)));
        assertTrue(status.droppedIds().isEmpty());

        // exact result counts over the 40 requests: duplicates created no records
        Map<Outcome, Integer> counts = new EnumMap<>(Outcome.class);
        for (RegistrationResult r : results) {
            counts.merge(r.outcome(), 1, Integer::sum);
        }
        Map<Outcome, Integer> expected = new EnumMap<>(Outcome.class);
        expected.put(Outcome.ENROLLED, 5);
        expected.put(Outcome.WAITLISTED, 3);
        expected.put(Outcome.ALREADY_ENROLLED, 5);
        expected.put(Outcome.ALREADY_WAITLISTED, 3);
        expected.put(Outcome.PREREQUISITE_NOT_MET, 10);
        expected.put(Outcome.WAITLIST_FULL, 14);
        assertEquals(expected, counts);

        // each learner's two results are consistent with where the learner ended up
        Map<Integer, List<Outcome>> byLearner = results.stream().collect(Collectors.groupingBy(
                RegistrationResult::learnerId,
                Collectors.mapping(RegistrationResult::outcome, Collectors.toList())));
        for (int id = 1; id <= 20; id++) {
            List<Outcome> outcomes = new ArrayList<>(byLearner.get(id));
            outcomes.sort(null);
            List<Outcome> want = enrolled.contains(id) ? List.of(Outcome.ENROLLED, Outcome.ALREADY_ENROLLED)
                    : waitlisted.contains(id) ? List.of(Outcome.WAITLISTED, Outcome.ALREADY_WAITLISTED)
                    : id > 15 ? List.of(Outcome.PREREQUISITE_NOT_MET, Outcome.PREREQUISITE_NOT_MET)
                    : List.of(Outcome.WAITLIST_FULL, Outcome.WAITLIST_FULL);
            assertEquals(want, outcomes, "results of learner " + id);
        }

        // FIFO: the position reported to each waitlisted learner is its place in the final queue
        List<Integer> queue = status.waitlistIds();
        List<Integer> positions = new ArrayList<>();
        for (RegistrationResult r : results) {
            if (r.outcome() == Outcome.WAITLISTED) {
                Matcher m = POSITION.matcher(r.message());
                assertTrue(m.find(), r.message());
                int position = Integer.parseInt(m.group(1));
                positions.add(position);
                assertEquals(r.learnerId(), queue.get(position - 1), "queue " + queue);
            }
        }
        positions.sort(null);
        assertEquals(List.of(1, 2, 3), positions);

        assertEquals(List.of(), Invariants.violations(status), "invariants 1-4, 6");
    }
}
