package com.courseregistration.cli;

import com.courseregistration.message.Outcome;
import com.courseregistration.message.StatusText;
import com.courseregistration.model.Learner;
import com.courseregistration.model.OfferingStatus;
import com.courseregistration.model.RegistrationResult;
import com.courseregistration.service.RegistrationService;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

/** Interactive command loop. Parses and prints only; all rules live in the service. */
public final class RegistrationCli {
    private final RegistrationService service;
    private final BufferedReader in;
    private final PrintStream out;
    private final Diagnostics diagnostics; // optional, may be null

    /** A CLI without diagnostics logging. */
    public RegistrationCli(RegistrationService service, BufferedReader in, PrintStream out) {
        this(service, in, out, null);
    }

    /** {@code diagnostics} is optional: pass null to run without diagnostics logging. */
    public RegistrationCli(RegistrationService service, BufferedReader in, PrintStream out, Diagnostics diagnostics) {
        if (service == null || in == null || out == null) {
            throw new IllegalArgumentException("service, in and out are required");
        }
        this.service = service;
        this.in = in;
        this.out = out;
        this.diagnostics = diagnostics;
    }

    /** Shows the help text, then reads commands until {@code exit} or end of input. */
    public void run() throws IOException {
        printMessage(Outcome.HELP);
        while (true) {
            out.print(StatusText.PROMPT);
            out.flush();
            String line = in.readLine();
            if (line == null) {
                out.println();
                return;
            }
            if (!handle(line)) {
                return;
            }
        }
    }

    /** Handles one line. Returns false when the session should end. */
    private boolean handle(String line) {
        try {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                return true;
            }
            String[] parts = trimmed.split("\\s+", 2);
            String command = parts[0].toLowerCase(Locale.ROOT);
            String rest = parts.length > 1 ? parts[1].trim() : "";
            switch (command) {
                case "enroll" -> idCommand(rest, service::enroll);
                case "drop" -> idCommand(rest, service::drop);
                case "status" -> {
                    if (rest.isEmpty()) {
                        printStatus();
                    } else {
                        printMessage(Outcome.UNKNOWN_COMMAND);
                    }
                }
                case "help" -> printMessage(rest.isEmpty() ? Outcome.HELP : Outcome.UNKNOWN_COMMAND);
                case "exit" -> {
                    if (rest.isEmpty()) {
                        printMessage(Outcome.GOODBYE);
                        return false;
                    }
                    printMessage(Outcome.UNKNOWN_COMMAND);
                }
                default -> printMessage(Outcome.UNKNOWN_COMMAND);
            }
        } catch (Exception e) {
            logQuietly("Unexpected error while handling command: " + line, e);
            printMessage(Outcome.UNEXPECTED_ERROR);
        }
        return true;
    }

    /** Diagnostics are optional and must never make the CLI fail. */
    private void logQuietly(String message, Throwable error) {
        if (diagnostics == null) {
            return;
        }
        try {
            diagnostics.log(message, error);
        } catch (Exception ignored) {
            // ignore: diagnostics are optional
        }
    }

    /** For enroll and drop the whole remainder of the line is the ID. */
    private void idCommand(String rest, IntFunction<RegistrationResult> action) {
        if (rest.isEmpty()) {
            printMessage(Outcome.MISSING_LEARNER_ID);
            return;
        }
        int id;
        try {
            id = Integer.parseInt(rest);
        } catch (NumberFormatException e) {
            print(RegistrationResult.of(Outcome.NOT_REGISTERED, 0, rest));
            return;
        }
        print(action.apply(id));
    }

    private void print(RegistrationResult result) {
        out.println(result.message());
        for (RegistrationResult followUp : result.followUps()) {
            out.println(followUp.message());
        }
        if (result.outcome().showStatus()) {
            printStatus();
        }
    }

    private void printMessage(Outcome outcome) {
        out.println(outcome.format());
    }

    private void printStatus() {
        OfferingStatus status = service.status();
        out.println(String.format(StatusText.HEADER, status.courseCode()));
        out.println(String.format(StatusText.ENROLLED_LINE,
                status.enrolled().size(), status.seatCapacity(), describe(status.enrolled())));
        out.println(String.format(StatusText.WAITLIST_LINE,
                status.waitlist().size(), status.waitlistCapacity(), describe(status.waitlist())));
    }

    private static String describe(List<Learner> learners) {
        if (learners.isEmpty()) {
            return StatusText.NONE;
        }
        return learners.stream()
                .map(l -> String.format(StatusText.LEARNER, l.id(), l.name()))
                .collect(Collectors.joining(StatusText.LIST_SEPARATOR));
    }
}
