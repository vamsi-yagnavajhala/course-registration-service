package com.courseregistration.message;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class OutcomeTest {

    @Test
    void everyTemplateEndsWithAPeriod() {
        for (Outcome outcome : Outcome.values()) {
            assertTrue(outcome.template().endsWith("."), outcome + " template must end with a period");
        }
    }

    @Test
    void statusIsPrintedOnlyAfterSuccessfulEnrollWaitlistOrDrop() {
        List<Outcome> withStatus = List.of(Outcome.ENROLLED, Outcome.WAITLISTED, Outcome.DROPPED);
        for (Outcome outcome : Outcome.values()) {
            assertEquals(withStatus.contains(outcome), outcome.showStatus(), outcome.name());
            if (outcome.showStatus()) {
                assertEquals(OutcomeType.SUCCESS, outcome.type());
            }
        }
    }

    @Test
    void thePromotionWordIsNeverPrinted() {
        for (Outcome outcome : Outcome.values()) {
            assertFalse(outcome.template().toLowerCase().contains("promot"), outcome.name());
        }
    }

    @Test
    void unexpectedErrorMessageIsGenericAndTakesNoArguments() {
        assertEquals("Something went wrong. Please try again.", Outcome.UNEXPECTED_ERROR.format());
    }

    @Test
    void messagesMatchTheDesign() {
        assertEquals("Learner 3 (learner_3) is enrolled.", Outcome.ENROLLED.format(3, "learner_3"));
        assertEquals("Learner 7 (learner_7) is added to the waitlist (position 2).", Outcome.WAITLISTED.format(7, "learner_7", 2));
        assertEquals("25 is not registered as a learner.", Outcome.NOT_REGISTERED.format("25"));
        assertEquals("Learner 6 (learner_6) is neither enrolled nor waitlisted: prerequisite not met.",
                Outcome.SKIPPED_INELIGIBLE.format(6, "learner_6"));
    }
}
