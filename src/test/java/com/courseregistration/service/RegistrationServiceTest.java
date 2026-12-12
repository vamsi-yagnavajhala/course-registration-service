package com.courseregistration.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.courseregistration.message.Outcome;
import com.courseregistration.message.OutcomeType;
import com.courseregistration.model.CourseOffering;
import com.courseregistration.model.OfferingStatus;
import com.courseregistration.model.RegistrationResult;
import com.courseregistration.testsupport.Fixtures;
import com.courseregistration.testsupport.Invariants;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Single-threaded service tests (design section 10). Every step also asserts the invariants. */
class RegistrationServiceTest {

    /** Rule that can mark learners ineligible after they joined the waitlist (design A9, test only). */
    static final class SwitchableRule extends PrerequisiteRule {
        private final Set<Integer> blocked = ConcurrentHashMap.newKeySet();

        SwitchableRule() {
            super(Set.of("CS101", "CS102"));
        }

        void block(int id) {
            blocked.add(id);
        }

        void unblock(int id) {
            blocked.remove(id);
        }

        @Override
        public boolean isSatisfiedBy(com.courseregistration.model.Learner learner) {
            return !blocked.contains(learner.id()) && super.isSatisfiedBy(learner);
        }
    }

    private RegistrationService service;

    @BeforeEach
    void setUp() {
        service = Fixtures.service();
    }

    // ----- helpers: every call checks invariants 1-7 afterwards -----

    private RegistrationResult enroll(int id) {
        return step(() -> service.enroll(id));
    }

    private RegistrationResult drop(int id) {
        return step(() -> service.drop(id));
    }

    private RegistrationResult step(java.util.function.Supplier<RegistrationResult> action) {
        OfferingStatus before = service.status();
        RegistrationResult result = action.get();
        OfferingStatus after = service.status();
        assertEquals(List.of(), Invariants.violations(after), "invariants 1-4, 6 after " + result.message());
        assertEquals(List.of(), Invariants.transitionViolations(before, after), "invariants 5, 6 after " + result.message());
        if (result.outcome().type() == OutcomeType.ERROR) {
            assertEquals(before, after, "invariant 7: rejected request must not change state: " + result.message());
        }
        return result;
    }

    private void assertRejected(RegistrationResult result, Outcome outcome, String message) {
        assertEquals(outcome, result.outcome());
        assertEquals(message, result.message());
        assertEquals(OutcomeType.ERROR, result.outcome().type());
        assertTrue(result.followUps().isEmpty());
    }

    private void fillSeatsAndWaitlist() {
        for (int id = 1; id <= 8; id++) {
            enroll(id);
        }
    }

    // ----- available capacity -----

    @Test
    void availableCapacity_eligibleLearnersEnrollWhileSeatsRemain() {
        for (int id = 1; id <= 5; id++) {
            RegistrationResult result = enroll(id);
            assertEquals(Outcome.ENROLLED, result.outcome());
            assertEquals(id, result.learnerId());
            assertEquals("Learner " + id + " (learner_" + id + ") is enrolled.", result.message());
        }
        assertEquals(List.of(1, 2, 3, 4, 5), service.status().enrolledIds());
        assertEquals(List.of(), service.status().waitlistIds());
    }

    // ----- full capacity -----

    @Test
    void fullCapacity_eligibleLearnerIsWaitlistedInOrderWithPosition() {
        Fixtures.enrollAll(service, 1, 5);
        RegistrationResult first = enroll(6);
        RegistrationResult second = enroll(7);
        RegistrationResult third = enroll(8);
        assertEquals(Outcome.WAITLISTED, first.outcome());
        assertEquals("Learner 6 (learner_6) is added to the waitlist (position 1).", first.message());
        assertEquals("Learner 7 (learner_7) is added to the waitlist (position 2).", second.message());
        assertEquals("Learner 8 (learner_8) is added to the waitlist (position 3).", third.message());
        assertEquals(List.of(1, 2, 3, 4, 5), service.status().enrolledIds());
        assertEquals(List.of(6, 7, 8), service.status().waitlistIds());
    }

    @Test
    void fullCapacity_whenWaitlistIsAlsoFullLearnerIsRejectedAndStateUnchanged() {
        fillSeatsAndWaitlist();
        OfferingStatus before = service.status();
        RegistrationResult result = enroll(9);
        assertRejected(result, Outcome.WAITLIST_FULL,
                "Waitlist is full. Learner 9 (learner_9) is not enrolled or waitlisted.");
        assertEquals(before, service.status());
    }

    // ----- duplicate requests -----

    @Test
    void duplicateEnroll_enrolledLearnerCreatesNoDuplicateAndChangesNothing() {
        enroll(3);
        OfferingStatus before = service.status();
        assertRejected(enroll(3), Outcome.ALREADY_ENROLLED, "Learner 3 (learner_3) is already enrolled.");
        assertEquals(before, service.status());
    }

    @Test
    void duplicateEnroll_waitlistedLearnerCreatesNoDuplicateAndChangesNothing() {
        fillSeatsAndWaitlist();
        OfferingStatus before = service.status();
        assertRejected(enroll(7), Outcome.ALREADY_WAITLISTED, "Learner 7 (learner_7) is already on the waitlist.");
        assertEquals(before, service.status());
        assertEquals(List.of(6, 7, 8), service.status().waitlistIds());
    }

    // ----- FIFO promotion -----

    @Test
    void fifoPromotion_waitlistedLearnersAreEnrolledInJoinOrderOneSeatPerDrop() {
        fillSeatsAndWaitlist();

        RegistrationResult first = drop(3);
        assertEquals(Outcome.DROPPED, first.outcome());
        assertEquals("Learner 3 (learner_3) is dropped.", first.message());
        assertEquals(1, first.followUps().size());
        assertEquals(Outcome.ENROLLED, first.followUps().get(0).outcome());
        assertEquals(6, first.followUps().get(0).learnerId());
        assertEquals("Learner 6 (learner_6) is enrolled.", first.followUps().get(0).message());
        assertEquals(List.of(1, 2, 4, 5, 6), service.status().enrolledIds());
        assertEquals(List.of(7, 8), service.status().waitlistIds());

        RegistrationResult second = drop(1);
        assertEquals(7, second.followUps().get(0).learnerId());
        RegistrationResult third = drop(5);
        assertEquals(8, third.followUps().get(0).learnerId());
        assertEquals(List.of(2, 4, 6, 7, 8), service.status().enrolledIds());
        assertEquals(List.of(), service.status().waitlistIds());
    }

    @Test
    void dropEnrolled_withEmptyWaitlistPromotesNobody() {
        Fixtures.enrollAll(service, 1, 5);
        RegistrationResult result = drop(2);
        assertEquals(Outcome.DROPPED, result.outcome());
        assertTrue(result.followUps().isEmpty());
        assertEquals(List.of(1, 3, 4, 5), service.status().enrolledIds());
    }

    @Test
    void dropFromWaitlist_removesLearnerWithoutPromotionAndLaterPositionsMoveUp() {
        fillSeatsAndWaitlist();
        RegistrationResult result = drop(7);
        assertEquals("Learner 7 (learner_7) is dropped.", result.message());
        assertTrue(result.followUps().isEmpty());
        assertEquals(List.of(1, 2, 3, 4, 5), service.status().enrolledIds());
        assertEquals(List.of(6, 8), service.status().waitlistIds());
        RegistrationResult next = enroll(9);
        assertEquals("Learner 9 (learner_9) is added to the waitlist (position 3).", next.message());
    }

    // ----- prerequisite failure -----

    @ParameterizedTest
    @ValueSource(ints = {16, 17, 18, 19, 20})
    void prerequisiteFailure_learnerIsRejectedAndNotEnrolled(int id) {
        RegistrationResult result = enroll(id);
        assertRejected(result, Outcome.PREREQUISITE_NOT_MET,
                "Learner " + id + " (learner_" + id + ") does not meet the prerequisite (CS101 and CS102).");
        assertEquals(List.of(), service.status().enrolledIds());
    }

    @ParameterizedTest
    @ValueSource(ints = {16, 17, 18, 19, 20})
    void prerequisiteFailure_learnerIsNotWaitlistedWhenCourseIsFull(int id) {
        Fixtures.enrollAll(service, 1, 5);
        assertRejected(enroll(id), Outcome.PREREQUISITE_NOT_MET,
                "Learner " + id + " (learner_" + id + ") does not meet the prerequisite (CS101 and CS102).");
        assertEquals(List.of(), service.status().waitlistIds());
    }

    // ----- invalid or repeated drops -----

    @Test
    void invalidDrop_unregisteredIdIsRejected() {
        assertRejected(drop(25), Outcome.NOT_REGISTERED, "25 is not registered as a learner.");
        assertRejected(drop(0), Outcome.NOT_REGISTERED, "0 is not registered as a learner.");
        assertRejected(drop(-3), Outcome.NOT_REGISTERED, "-3 is not registered as a learner.");
    }

    @Test
    void invalidDrop_learnerNeverInTheCourseIsRejected() {
        enroll(1);
        assertRejected(drop(4), Outcome.NOT_ENROLLED_OR_WAITLISTED, "Learner 4 (learner_4) is not enrolled or waitlisted.");
        assertRejected(drop(18), Outcome.NOT_ENROLLED_OR_WAITLISTED, "Learner 18 (learner_18) is not enrolled or waitlisted.");
    }

    @Test
    void repeatedDrop_secondDropOfSameLearnerIsRejectedAndDoesNotPromoteAgain() {
        fillSeatsAndWaitlist();
        drop(3);
        OfferingStatus before = service.status();
        assertRejected(drop(3), Outcome.ALREADY_DROPPED, "Learner 3 (learner_3) has already dropped.");
        assertEquals(before, service.status());
        assertEquals(List.of(7, 8), service.status().waitlistIds());
    }

    @Test
    void repeatedDrop_droppedWaitlistedLearnerCannotDropAgain() {
        fillSeatsAndWaitlist();
        drop(7);
        assertRejected(drop(7), Outcome.ALREADY_DROPPED, "Learner 7 (learner_7) has already dropped.");
    }

    @Test
    void invalidEnroll_unregisteredIdIsRejected() {
        assertRejected(enroll(25), Outcome.NOT_REGISTERED, "25 is not registered as a learner.");
    }

    // ----- re-enroll after drop, waitlist reopening -----

    @Test
    void reEnrollAfterDrop_droppedEnrolledLearnerCannotEnrollAgain() {
        Fixtures.enrollAll(service, 1, 3);
        drop(3);
        assertRejected(enroll(3), Outcome.PREVIOUSLY_DROPPED, "Learner 3 (learner_3) dropped earlier and cannot re-enroll.");
    }

    @Test
    void reEnrollAfterDrop_droppedWaitlistedLearnerCannotEnrollOrRejoinWaitlist() {
        fillSeatsAndWaitlist();
        drop(7);
        assertRejected(enroll(7), Outcome.PREVIOUSLY_DROPPED, "Learner 7 (learner_7) dropped earlier and cannot re-enroll.");
        drop(1); // a seat opens and 6 is promoted
        drop(2); // 8 is promoted, waitlist empty
        assertRejected(enroll(7), Outcome.PREVIOUSLY_DROPPED, "Learner 7 (learner_7) dropped earlier and cannot re-enroll.");
        assertFalse(service.status().enrolledIds().contains(7));
    }

    @Test
    void waitlistReopens_learnerRejectedForFullWaitlistCanJoinAfterAWaitlistedLearnerDrops() {
        fillSeatsAndWaitlist();
        assertEquals(Outcome.WAITLIST_FULL, enroll(9).outcome());
        drop(6);
        RegistrationResult retry = enroll(9);
        assertEquals(Outcome.WAITLISTED, retry.outcome());
        assertEquals("Learner 9 (learner_9) is added to the waitlist (position 3).", retry.message());
        assertEquals(List.of(7, 8, 9), service.status().waitlistIds());
    }

    @Test
    void waitlistReopens_learnerRejectedForFullWaitlistCanJoinAfterAnEnrolledLearnerDropsAndPromotes() {
        fillSeatsAndWaitlist();
        assertEquals(Outcome.WAITLIST_FULL, enroll(9).outcome());
        drop(1);
        assertEquals(Outcome.WAITLISTED, enroll(9).outcome());
        assertEquals(List.of(7, 8, 9), service.status().waitlistIds());
    }

    // ----- skip policy (design A9, test only) -----

    @Test
    void skipPolicy_ineligibleHeadIsRemovedNotDroppedAndNextLearnerIsEnrolled() {
        SwitchableRule rule = new SwitchableRule();
        service = Fixtures.service(rule);
        for (int id = 1; id <= 7; id++) {
            enroll(id);
        }
        rule.block(6); // 6 stops meeting the prerequisite after joining the waitlist

        RegistrationResult result = drop(1);

        assertEquals(Outcome.DROPPED, result.outcome());
        assertEquals(2, result.followUps().size());
        assertEquals(Outcome.SKIPPED_INELIGIBLE, result.followUps().get(0).outcome());
        assertEquals(6, result.followUps().get(0).learnerId());
        assertEquals("Learner 6 (learner_6) is neither enrolled nor waitlisted: prerequisite not met.",
                result.followUps().get(0).message());
        assertEquals(Outcome.ENROLLED, result.followUps().get(1).outcome());
        assertEquals(7, result.followUps().get(1).learnerId());
        OfferingStatus status = service.status();
        assertEquals(List.of(2, 3, 4, 5, 7), status.enrolledIds());
        assertEquals(List.of(), status.waitlistIds());
        assertFalse(status.droppedIds().contains(6), "a skipped learner is not a drop");

        // Once eligible again, the skipped learner may enroll later (here: join the waitlist).
        rule.unblock(6);
        RegistrationResult later = enroll(6);
        assertEquals(Outcome.WAITLISTED, later.outcome());
    }

    @Test
    void skipPolicy_allWaitlistedLearnersIneligibleLeavesSeatOpenForNextEnroll() {
        SwitchableRule rule = new SwitchableRule();
        service = Fixtures.service(rule);
        for (int id = 1; id <= 7; id++) {
            enroll(id);
        }
        rule.block(6);
        rule.block(7);

        RegistrationResult result = drop(1);

        assertEquals(List.of(Outcome.SKIPPED_INELIGIBLE, Outcome.SKIPPED_INELIGIBLE),
                result.followUps().stream().map(RegistrationResult::outcome).toList());
        assertEquals(List.of(2, 3, 4, 5), service.status().enrolledIds());
        assertEquals(List.of(), service.status().waitlistIds());
        assertEquals(Outcome.ENROLLED, enroll(9).outcome());
    }

    // ----- misc -----

    @Test
    void statusIsASnapshotThatLaterChangesDoNotAffect() {
        enroll(1);
        OfferingStatus snapshot = service.status();
        enroll(2);
        assertEquals(List.of(1), snapshot.enrolledIds());
        assertEquals(List.of(1, 2), service.status().enrolledIds());
    }

    @Test
    void constructorsRejectMissingArguments() {
        assertThrows(IllegalArgumentException.class,
                () -> new RegistrationService(null, LearnerRegistry.seeded(), PrerequisiteRule.cs201()));
        assertThrows(IllegalArgumentException.class,
                () -> new RegistrationService(Fixtures.offering(), null, PrerequisiteRule.cs201()));
        assertThrows(IllegalArgumentException.class,
                () -> new RegistrationService(Fixtures.offering(), LearnerRegistry.seeded(), null));
        assertThrows(IllegalArgumentException.class, () -> new CourseOffering("CS201", 0, 3));
    }
}
