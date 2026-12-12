package com.courseregistration.cli;

import com.courseregistration.model.CourseOffering;
import com.courseregistration.service.LearnerRegistry;
import com.courseregistration.service.PrerequisiteRule;
import com.courseregistration.service.RegistrationService;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/** Starts the interactive CS201 registration session. State lives in memory only. */
public final class Main {
    static final Path LOG_FILE = Path.of("logs", "course-registration.log");

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        LearnerRegistry registry = LearnerRegistry.seeded();
        RegistrationService service = new RegistrationService(
                new CourseOffering("CS201", 5, 3), registry, PrerequisiteRule.cs201());
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);

        Diagnostics diagnostics;
        try {
            diagnostics = new Diagnostics(LOG_FILE);
        } catch (IOException | RuntimeException e) {
            diagnostics = Diagnostics.discarding();
        }
        try (Diagnostics ignored = diagnostics) {
            new RegistrationCli(service, in, out, diagnostics.logger()).run();
        }
    }
}
