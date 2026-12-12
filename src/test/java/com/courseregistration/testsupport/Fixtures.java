package com.courseregistration.testsupport;

import com.courseregistration.model.CourseOffering;
import com.courseregistration.service.LearnerRegistry;
import com.courseregistration.service.PrerequisiteRule;
import com.courseregistration.service.RegistrationService;

/** Builds fresh services so each test starts clean. */
public final class Fixtures {
    private Fixtures() {
    }

    public static CourseOffering offering() {
        return new CourseOffering("CS201", 5, 3);
    }

    public static RegistrationService service() {
        return service(PrerequisiteRule.cs201());
    }

    public static RegistrationService service(PrerequisiteRule rule) {
        return new RegistrationService(offering(), LearnerRegistry.seeded(), rule);
    }

    public static void enrollAll(RegistrationService service, int fromId, int toId) {
        for (int id = fromId; id <= toId; id++) {
            service.enroll(id);
        }
    }
}
