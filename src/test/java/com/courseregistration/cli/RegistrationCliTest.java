package com.courseregistration.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.courseregistration.message.Outcome;
import com.courseregistration.message.StatusText;
import com.courseregistration.model.RegistrationResult;
import com.courseregistration.service.RegistrationService;
import com.courseregistration.testsupport.Fixtures;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RegistrationCliTest {
    private static final String P = StatusText.PROMPT;

    @TempDir
    Path tmp;

    /** Runs a scripted session and returns the raw output. The diagnostics log goes to a temp folder. */
    private String session(RegistrationService service, String... lines) throws IOException {
        String input = String.join("\n", lines) + "\n";
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
                Diagnostics diagnostics = new Diagnostics(tmp.resolve("logs").resolve("test.log"))) {
            new RegistrationCli(service, new BufferedReader(new StringReader(input)), out, diagnostics.logger()).run();
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    private String session(String... lines) throws IOException {
        return session(Fixtures.service(), lines);
    }

    private static String status(String enrolled, int enrolledCount, String waitlist, int waitlistCount) {
        return "CS201 status:\n"
                + "Enrolled (" + enrolledCount + "/5): " + enrolled + ".\n"
                + "Waitlist (" + waitlistCount + "/3): " + waitlist + ".\n";
    }

    private static String l(int id) {
        return "Learner " + id + " (learner_" + id + ")";
    }

    @Test
    void enrollPrintsMessageThenStatus() throws IOException {
        String out = session("enroll 1", "exit");
        assertEquals(P + l(1) + " is enrolled.\n" + status(l(1), 1, "none", 0) + P + "Goodbye.\n", out);
    }

    @Test
    void rejectedRequestPrintsOnlyItsMessageAndNoStatus() throws IOException {
        String out = session("enroll 18", "drop 4", "exit");
        assertEquals(P + l(18) + " does not meet the prerequisite (CS101 and CS102).\n"
                + P + l(4) + " is not enrolled or waitlisted.\n"
                + P + "Goodbye.\n", out);
        assertFalse(out.contains("status:"));
    }

    @Test
    void fullSessionFillsSeatsAndWaitlistRejectsDropsPromotesAndBlocksReEnroll() throws IOException {
        String out = session(
                "enroll 1", "enroll 2", "enroll 3", "enroll 4", "enroll 5",
                "enroll 6", "enroll 7", "enroll 8",
                "enroll 9",          // waitlist full
                "enroll 18",         // prerequisite
                "drop 3",            // drop with promotion of 6
                "enroll 3",          // re-enroll after drop
                "drop 7",            // waitlisted learner drops
                "status",
                "exit");
        String five = String.join(", ", l(1), l(2), l(4), l(5), l(6));
        String expected = P + l(1) + " is enrolled.\n" + status(l(1), 1, "none", 0)
                + P + l(2) + " is enrolled.\n" + status(l(1) + ", " + l(2), 2, "none", 0)
                + P + l(3) + " is enrolled.\n" + status(String.join(", ", l(1), l(2), l(3)), 3, "none", 0)
                + P + l(4) + " is enrolled.\n" + status(String.join(", ", l(1), l(2), l(3), l(4)), 4, "none", 0)
                + P + l(5) + " is enrolled.\n"
                + status(String.join(", ", l(1), l(2), l(3), l(4), l(5)), 5, "none", 0)
                + P + l(6) + " is added to the waitlist (position 1).\n"
                + status(String.join(", ", l(1), l(2), l(3), l(4), l(5)), 5, l(6), 1)
                + P + l(7) + " is added to the waitlist (position 2).\n"
                + status(String.join(", ", l(1), l(2), l(3), l(4), l(5)), 5, l(6) + ", " + l(7), 2)
                + P + l(8) + " is added to the waitlist (position 3).\n"
                + status(String.join(", ", l(1), l(2), l(3), l(4), l(5)), 5, String.join(", ", l(6), l(7), l(8)), 3)
                + P + "Waitlist is full. " + l(9) + " is not enrolled or waitlisted.\n"
                + P + l(18) + " does not meet the prerequisite (CS101 and CS102).\n"
                + P + l(3) + " is dropped.\n" + l(6) + " is enrolled.\n"
                + status(five, 5, l(7) + ", " + l(8), 2)
                + P + l(3) + " dropped earlier and cannot re-enroll.\n"
                + P + l(7) + " is dropped.\n" + status(five, 5, l(8), 1)
                + P + status(five, 5, l(8), 1)
                + P + "Goodbye.\n";
        assertEquals(expected, out);
    }

    @Test
    void badInputGetsClearMessagesAndTheSessionContinues() throws IOException {
        String out = session(
                "enroll", "drop", "enroll abc", "enroll 25", "drop 25", "enroll 1 2", "enroll 99999999999",
                "frobnicate", "status now", "help me", "exit now", "", "   ", "exit");
        assertEquals(P + "Learner ID is required.\n"
                + P + "Learner ID is required.\n"
                + P + "abc is not registered as a learner.\n"
                + P + "25 is not registered as a learner.\n"
                + P + "25 is not registered as a learner.\n"
                + P + "1 2 is not registered as a learner.\n"
                + P + "99999999999 is not registered as a learner.\n"
                + P + "Unknown command. Use: enroll <id>, drop <id>, status, help, exit.\n"
                + P + "Unknown command. Use: enroll <id>, drop <id>, status, help, exit.\n"
                + P + "Unknown command. Use: enroll <id>, drop <id>, status, help, exit.\n"
                + P + "Unknown command. Use: enroll <id>, drop <id>, status, help, exit.\n"
                + P + P + P + "Goodbye.\n", out);
    }

    @Test
    void commandsAreCaseInsensitiveAndSpacesAreTrimmed() throws IOException {
        String out = session("  ENROLL   2  ", "Status", "HELP", "EXIT");
        assertEquals(P + l(2) + " is enrolled.\n" + status(l(2), 1, "none", 0)
                + P + status(l(2), 1, "none", 0)
                + P + "Commands: enroll <id>, drop <id>, status, help, exit.\n"
                + P + "Goodbye.\n", out);
    }

    @Test
    void exitStopsTheSessionSoLaterLinesAreNotProcessed() throws IOException {
        RegistrationService service = Fixtures.service();
        session(service, "exit", "enroll 1");
        assertEquals(List.of(), service.status().enrolledIds());
    }

    @Test
    void endOfInputWithoutExitEndsTheSessionCleanly() throws IOException {
        RegistrationService service = Fixtures.service();
        String out = session(service, "enroll 1");
        assertEquals(P + l(1) + " is enrolled.\n" + status(l(1), 1, "none", 0) + P + "\n", out);
        assertEquals(List.of(1), service.status().enrolledIds());
    }

    @Test
    void unexpectedErrorShowsOnlyAGenericMessageLogsDetailsAndKeepsRunning() throws IOException {
        RegistrationService failing = new RegistrationService(
                Fixtures.offering(), com.courseregistration.service.LearnerRegistry.seeded(),
                com.courseregistration.service.PrerequisiteRule.cs201()) {
            @Override
            public synchronized RegistrationResult enroll(int learnerId) {
                throw new IllegalStateException("secret internal detail 12345");
            }
        };
        Path log = tmp.resolve("logs").resolve("diag.log");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
                Diagnostics diagnostics = new Diagnostics(log)) {
            String input = "enroll 1\ndrop 4\nexit\n";
            new RegistrationCli(failing, new BufferedReader(new StringReader(input)), out, diagnostics.logger()).run();
        }
        String out = bytes.toString(StandardCharsets.UTF_8);

        assertEquals(P + "Something went wrong. Please try again.\n"
                + P + l(4) + " is not enrolled or waitlisted.\n"   // the session kept reading commands
                + P + "Goodbye.\n", out);
        assertFalse(out.contains("secret internal detail"));
        assertFalse(out.contains("IllegalStateException"));
        assertFalse(out.contains("\tat "));

        String logged = Files.readString(log);
        assertTrue(logged.contains("secret internal detail 12345"));
        assertTrue(logged.contains("IllegalStateException"));
        assertTrue(logged.contains("enroll 1"), "the command that triggered it is logged");
    }

    @Test
    void diagnosticsCreatesItsFolderAndNeverUsesTheConsoleHandlers() throws IOException {
        Path log = tmp.resolve("does").resolve("not").resolve("exist").resolve("x.log");
        try (Diagnostics diagnostics = new Diagnostics(log)) {
            assertFalse(diagnostics.logger().getUseParentHandlers());
            diagnostics.logger().severe("hello");
        }
        assertTrue(Files.exists(log));
        assertTrue(Files.readString(log).contains("hello"));
    }

    @Test
    void everyLineTheCliPrintsComesFromAnOutcomeTemplateOrAStatusConstant() throws IOException {
        String out = session(
                "enroll 1", "enroll 2", "enroll 3", "enroll 4", "enroll 5", "enroll 6", "enroll 7", "enroll 8",
                "enroll 9", "enroll 18", "enroll 1", "enroll 6", "drop 3", "drop 3", "enroll 3", "drop 7",
                "drop 12", "drop 25", "enroll abc", "enroll", "drop", "bogus", "help", "status", "exit");
        List<Pattern> allowed = new ArrayList<>();
        for (Outcome outcome : Outcome.values()) {
            allowed.add(templatePattern(outcome.template()));
        }
        allowed.add(templatePattern(StatusText.HEADER));
        allowed.add(templatePattern(StatusText.ENROLLED_LINE));
        allowed.add(templatePattern(StatusText.WAITLIST_LINE));
        for (String line : out.split("\n")) {
            String text = line.startsWith(P) ? line.substring(P.length()) : line;
            while (text.startsWith(P)) {
                text = text.substring(P.length());
            }
            if (text.isEmpty()) {
                continue;
            }
            final String candidate = text;
            assertTrue(allowed.stream().anyMatch(p -> p.matcher(candidate).matches()),
                    "line is not from the message catalog: " + candidate);
        }
    }

    private static Pattern templatePattern(String template) {
        StringBuilder regex = new StringBuilder();
        java.util.regex.Matcher m = Pattern.compile("%[ds]").matcher(template);
        int last = 0;
        while (m.find()) {
            regex.append(Pattern.quote(template.substring(last, m.start())));
            regex.append(m.group().equals("%d") ? "\\d+" : ".+");
            last = m.end();
        }
        regex.append(Pattern.quote(template.substring(last)));
        return Pattern.compile(regex.toString());
    }

    @Test
    void statusBlockForEmptyOfferingShowsNone() throws IOException {
        assertEquals(P + status("none", 0, "none", 0) + P + "Goodbye.\n", session("status", "exit"));
    }
}
