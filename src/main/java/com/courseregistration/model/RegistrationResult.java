package com.courseregistration.model;

import com.courseregistration.message.Outcome;
import java.util.List;

/**
 * Result of one request. {@code learnerId} is the learner the result is about, or 0 when no
 * registered learner is involved. {@code followUps} holds the promotion ({@code ENROLLED}) or
 * skip ({@code SKIPPED_INELIGIBLE}) results produced by a drop.
 */
public record RegistrationResult(Outcome outcome, int learnerId, String message, List<RegistrationResult> followUps) {

    public RegistrationResult {
        followUps = List.copyOf(followUps);
    }

    /** Builds a result whose message is the outcome's template filled with {@code args}. */
    public static RegistrationResult of(Outcome outcome, int learnerId, Object... args) {
        return new RegistrationResult(outcome, learnerId, outcome.format(args), List.of());
    }

    public RegistrationResult withFollowUps(List<RegistrationResult> followUps) {
        return new RegistrationResult(outcome, learnerId, message, followUps);
    }
}
