package com.courseregistration.cli;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.courseregistration.message.Outcome;
import com.courseregistration.message.StatusText;
import com.courseregistration.model.RegistrationResult;
import com.courseregistration.service.LearnerRegistry;
import com.courseregistration.service.PrerequisiteRule;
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
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RegistrationCliTest {
    private static final String P = StatusText.PROMPT;
    /** The help text the CLI shows when it starts (and for the help command). */
    private static final String HELP = "Commands: enroll <id>, drop <id>, status, help, exit.\n";
    private static final String UNKNOWN = "Unknown command. Use: enroll <id>, drop <id>, status, help, exit.\n";

    @TempDir
    Path tmp;

    private static RegistrationService failingEnrollService() {
        return new RegistrationService(Fixtures.offering(), LearnerRegistry.seeded(), PrerequisiteRule.cs201()) {
            @Override
            public synchronized RegistrationResult enroll(int learnerId) {
                throw new IllegalStateException("secret internal detail 12345");
            }
        };
    }

    private static String run(RegistrationService service, Diagnostics diagnostics, String... lines) throws IOException {
        String input = lines.length == 0 ? "" : String.join("\n", lines) + "\n";
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            BufferedReader in = new BufferedReader(new StringReader(input));
            RegistrationCli cli = diagnostics == null
                    ? new RegistrationCli(service, in, out)
                    : new RegistrationCli(service, in, out, diagnostics);
            cli.run();
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    /** Runs a scripted session. The diagnostics log goes to a temporary folder. */
    private String session(RegistrationService service, String... lines) throws IOException {
        try (Diagnostics diagnostics = new Diagnostics(tmp.resolve("logs").resolve("test.log"))) {
            return run(service, diagnostics, lines);
        }
    }

    private String session(String... lines) throws IOException {
        return session(Fixtures.service(), lines);
    }

    /** Message line for a learner, as in {@code Outcome} templates. */
    private static String l(int id) {
        return "Learner " + id + " (learner_" + id + ")";
    }

    /** Learner as listed in the status block. */
    private static String s(int id) {
        return "Learner ID: " + id + " (Name: learner_" + id + ")";
    }

    private static String list(int... ids) {
        if (ids.length == 0) {
            return "none";
        }
        List<String> parts = new ArrayList<>();
        for (int id : ids) {
            parts.add(s(id));
        }
        return String.join(", ", parts);
    }

    private static String status(int[] enrolled, int... waitlist) {
        return "CS201 status:\n"
                + "Enrolled (" + enrolled.length + "/5): " + list(enrolled) + ".\n"
                + "Waitlist (" + waitlist.length + "/3): " + list(waitlist) + ".\n";
    }

    private static int[] ids(int... ids) {
        return ids;
    }

    // ----- start-up help -----

    @Test
    void sessionStartsByShowingTheHelpTextBeforeTheFirstPrompt() throws IOException {
        assertEquals(HELP + P + "Goodbye.\n", session("exit"));
    }

    @Test
    void helpTextAlsoShownAtStartWhenInputIsEmpty() throws IOException {
        assertEquals(HELP + P + "\n", run(Fixtures.service(), null));
    }

    // ----- messages and status -----

    @Test
    void enrollPrintsMessageThenStatus() throws IOException {
        String out = session("enroll 1", "exit");
        assertEquals(HELP + P + l(1) + " is enrolled.\n" + status(ids(1)) + P + "Goodbye.\n", out);
    }

    @Test
    void statusBlockListsLearnersWithIdAndNameLabels() throws IOException {
        String out = session("enroll 3", "status", "exit");
        assertTrue(out.contains("Enrolled (1/5): Learner ID: 3 (Name: learner_3)."), out);
        assertFalse(out.contains("Enrolled (1/5): Learner 3 (learner_3)"), out);
        assertEquals("Learner ID: 3 (Name: learner_3)", String.format(StatusText.LEARNER, 3, "learner_3"));
    }

    @Test
    void rejectedRequestPrintsOnlyItsMessageAndNoStatus() throws IOException {
        String out = session("enroll 18", "drop 4", "exit");
        assertEquals(HELP + P + l(18) + " does not meet the prerequisite (CS101 and CS102).\n"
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
        String expected = HELP
                + P + l(1) + " is enrolled.\n" + status(ids(1))
                + P + l(2) + " is enrolled.\n" + status(ids(1, 2))
                + P + l(3) + " is enrolled.\n" + status(ids(1, 2, 3))
                + P + l(4) + " is enrolled.\n" + status(ids(1, 2, 3, 4))
                + P + l(5) + " is enrolled.\n" + status(ids(1, 2, 3, 4, 5))
                + P + l(6) + " is added to the waitlist (position 1).\n" + status(ids(1, 2, 3, 4, 5), 6)
                + P + l(7) + " is added to the waitlist (position 2).\n" + status(ids(1, 2, 3, 4, 5), 6, 7)
                + P + l(8) + " is added to the waitlist (position 3).\n" + status(ids(1, 2, 3, 4, 5), 6, 7, 8)
                + P + "Waitlist is full. " + l(9) + " is not enrolled or waitlisted.\n"
                + P + l(18) + " does not meet the prerequisite (CS101 and CS102).\n"
                + P + l(3) + " is dropped.\n" + l(6) + " is enrolled.\n" + status(ids(1, 2, 4, 5, 6), 7, 8)
                + P + l(3) + " dropped earlier and cannot re-enroll.\n"
                + P + l(7) + " is dropped.\n" + status(ids(1, 2, 4, 5, 6), 8)
                + P + status(ids(1, 2, 4, 5, 6), 8)
                + P + "Goodbye.\n";
        assertEquals(expected, out);
    }

    @Test
    void badInputGetsClearMessagesAndTheSessionContinues() throws IOException {
        String out = session(
                "enroll", "drop", "enroll abc", "enroll 25", "drop 25", "enroll 1 2", "enroll 99999999999",
                "frobnicate", "status now", "help me", "exit now", "", "   ", "exit");
        assertEquals(HELP
                + P + "Learner ID is required.\n"
                + P + "Learner ID is required.\n"
                + P + "abc is not registered as a learner.\n"
                + P + "25 is not registered as a learner.\n"
                + P + "25 is not registered as a learner.\n"
                + P + "1 2 is not registered as a learner.\n"
                + P + "99999999999 is not registered as a learner.\n"
                + P + UNKNOWN
                + P + UNKNOWN
                + P + UNKNOWN
                + P + UNKNOWN
                + P + P + P + "Goodbye.\n", out);
    }

    @Test
    void commandsAreCaseInsensitiveAndSpacesAreTrimmed() throws IOException {
        String out = session("  ENROLL   2  ", "Status", "HELP", "EXIT");
        assertEquals(HELP
                + P + l(2) + " is enrolled.\n" + status(ids(2))
                + P + status(ids(2))
                + P + HELP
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
        assertEquals(HELP + P + l(1) + " is enrolled.\n" + status(ids(1)) + P + "\n", out);
        assertEquals(List.of(1), service.status().enrolledIds());
    }

    @Test
    void statusBlockForEmptyOfferingShowsNone() throws IOException {
        assertEquals(HELP + P + status(ids()) + P + "Goodbye.\n", session("status", "exit"));
    }

    // ----- unexpected errors and optional diagnostics -----

    @Test
    void unexpectedErrorShowsOnlyAGenericMessageLogsDetailsAndKeepsRunning() throws IOException {
        Path log = tmp.resolve("logs").resolve("diag.log");
        String out;
        try (Diagnostics diagnostics = new Diagnostics(log)) {
            out = run(failingEnrollService(), diagnostics, "enroll 1", "drop 4", "exit");
        }
        assertEquals(HELP + P + "Something went wrong. Please try again.\n"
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
    void cliRunsWithoutDiagnosticsAndUnexpectedErrorsStillShowOnlyTheGenericMessage() throws IOException {
        String out = run(failingEnrollService(), null, "enroll 1", "drop 4", "exit");
        assertEquals(HELP + P + "Something went wrong. Please try again.\n"
                + P + l(4) + " is not enrolled or waitlisted.\n"
                + P + "Goodbye.\n", out);
    }

    @Test
    void cliIgnoresADiagnosticsObjectThatFails() throws IOException {
        Diagnostics broken = new Diagnostics(tmp.resolve("logs").resolve("broken.log")) {
            @Override
            public void log(String message, Throwable error) {
                throw new IllegalStateException("diagnostics are broken");
            }
        };
        String out = run(failingEnrollService(), broken, "enroll 1", "exit");
        broken.close();
        assertEquals(HELP + P + "Something went wrong. Please try again.\n" + P + "Goodbye.\n", out);
    }

    @Test
    void cliWorksWhenTheLogFileCannotBeCreated() throws IOException {
        Path notAFolder = Files.writeString(tmp.resolve("plain-file"), "x");
        Diagnostics unusable = new Diagnostics(notAFolder.resolve("logs").resolve("x.log"));
        String out = run(failingEnrollService(), unusable, "enroll 1", "exit");
        unusable.close();
        assertEquals(HELP + P + "Something went wrong. Please try again.\n" + P + "Goodbye.\n", out);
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
    void diagnosticsNeverThrowsWhenTheFolderOrFileCannotBeUsed() throws IOException {
        Path notAFolder = Files.writeString(tmp.resolve("plain-file"), "x");
        Diagnostics beneathAFile = assertDoesNotThrow(() -> new Diagnostics(notAFolder.resolve("logs").resolve("x.log")));
        assertDoesNotThrow(() -> beneathAFile.log("ignored", new RuntimeException("boom")));
        assertDoesNotThrow(beneathAFile::close);
        assertDoesNotThrow(beneathAFile::close); // closing twice is also fine

        Diagnostics asFolder = assertDoesNotThrow(() -> new Diagnostics(tmp)); // the path is an existing folder
        assertDoesNotThrow(() -> asFolder.log("ignored", null));
        assertDoesNotThrow(asFolder::close);

        Diagnostics nothing = assertDoesNotThrow(() -> new Diagnostics(null));
        assertFalse(nothing.logger().getUseParentHandlers());
        assertDoesNotThrow(() -> nothing.log("ignored", new RuntimeException("boom")));
        assertDoesNotThrow(nothing::close);
    }

    @Test
    void diagnosticsWriteProblemsNeverReachTheConsole() throws IOException {
        PrintStream originalErr = System.err;
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        System.setErr(new PrintStream(err, true, StandardCharsets.UTF_8));
        try {
            Diagnostics diagnostics = new Diagnostics(tmp.resolve("logs").resolve("closed.log"));
            diagnostics.close(); // handler removed, further logging goes nowhere
            diagnostics.log("after close", new RuntimeException("boom"));
            diagnostics.logger().severe("also after close");
        } finally {
            System.setErr(originalErr);
        }
        assertEquals("", err.toString(StandardCharsets.UTF_8));
    }

    @Test
    void constructorRejectsMissingRequiredArguments() {
        BufferedReader in = new BufferedReader(new StringReader(""));
        PrintStream out = new PrintStream(new ByteArrayOutputStream());
        assertThrows(IllegalArgumentException.class, () -> new RegistrationCli(null, in, out));
        assertThrows(IllegalArgumentException.class, () -> new RegistrationCli(Fixtures.service(), null, out));
        assertThrows(IllegalArgumentException.class, () -> new RegistrationCli(Fixtures.service(), in, null));
    }

    // ----- message catalog -----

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
            String text = line;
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
        assertEquals(HELP.trim(), out.split("\n")[0], "the first line is the help text");
        assertEquals(List.of(), Pattern.compile("Learner \\d+ \\(learner_\\d+\\)(, |\\.$)").matcher(
                out.lines().filter(x -> x.startsWith("Enrolled (") || x.startsWith("Waitlist (")).collect(Collectors.joining("\n")))
                .results().map(r -> r.group()).toList(),
                "status lines use the ID/Name labels, not the message format");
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
}
