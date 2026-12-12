package com.courseregistration.model;

import java.util.List;
import java.util.Set;

/** Immutable snapshot of the offering's state, in enrollment and FIFO waitlist order. */
public record OfferingStatus(
        String courseCode,
        int seatCapacity,
        int waitlistCapacity,
        List<Learner> enrolled,
        List<Learner> waitlist,
        Set<Integer> droppedIds) {

    public OfferingStatus {
        enrolled = List.copyOf(enrolled);
        waitlist = List.copyOf(waitlist);
        droppedIds = Set.copyOf(droppedIds);
    }

    public List<Integer> enrolledIds() {
        return enrolled.stream().map(Learner::id).toList();
    }

    public List<Integer> waitlistIds() {
        return waitlist.stream().map(Learner::id).toList();
    }
}
