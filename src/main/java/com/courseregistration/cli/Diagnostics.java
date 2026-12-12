package com.courseregistration.cli;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.ErrorManager;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Diagnostics log (design section 9). Technical details go to a file, never to the console: the
 * logger does not use the parent (console) handlers.
 *
 * <p>Diagnostics are best effort and never throw. If the folder or file cannot be created or
 * written, every problem is ignored and the log is simply not written, so a file system problem
 * can never make the CLI fail.
 */
public class Diagnostics implements AutoCloseable {
    private final Logger logger;

    /** Opens the log file, creating its folder if missing. Never throws. */
    public Diagnostics(Path logFile) {
        Logger created = Logger.getAnonymousLogger();
        try {
            created.setUseParentHandlers(false);
            Path parent = logFile.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            FileHandler handler = new FileHandler(logFile.toString(), true);
            handler.setFormatter(new SimpleFormatter());
            handler.setErrorManager(new ErrorManager() {
                @Override
                public synchronized void error(String msg, Exception ex, int code) {
                    // ignore write errors: nothing may reach the console
                }
            });
            created.addHandler(handler);
        } catch (Exception ignored) {
            // diagnostics are optional: continue without a log file
        }
        this.logger = created;
    }

    /** Logs an error with its stack trace. Never throws. */
    public void log(String message, Throwable error) {
        try {
            logger.log(Level.SEVERE, message, error);
        } catch (Exception ignored) {
            // diagnostics are optional
        }
    }

    public Logger logger() {
        return logger;
    }

    /** Closes the log file. Never throws. */
    @Override
    public void close() {
        try {
            for (Handler handler : logger.getHandlers()) {
                handler.close();
                logger.removeHandler(handler);
            }
        } catch (Exception ignored) {
            // diagnostics are optional
        }
    }
}
