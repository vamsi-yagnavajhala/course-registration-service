package com.courseregistration.model;

/** The single course offering: code and fixed capacities. */
public record CourseOffering(String courseCode, int seatCapacity, int waitlistCapacity) {
    public CourseOffering {
        if (courseCode == null || courseCode.isBlank()) {
            throw new IllegalArgumentException("courseCode is required");
        }
        if (seatCapacity < 1 || waitlistCapacity < 1) {
            throw new IllegalArgumentException("capacities must be positive");
        }
    }
}
