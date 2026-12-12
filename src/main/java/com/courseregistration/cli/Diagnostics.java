package com.courseregistration.cli;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Diagnostics log (design section 9). Technical details go to a file, never to the console:
 * the logger does not use the parent (console) handlers.
 */
public final class Diagnostics implements AutoCloseable {
    private final Logger logger;

    /** Opens the log file, creating its folder if missing. */
    public Diagnostics(Path logFile) throws IOException {
        Path parent = logFile.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        FileHandler handler = new FileHandler(logFile.toString(), true);
        handler.setFormatter(new SimpleFormatter());
        this.logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(handler);
    }

    private Diagnostics() {
        this.logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
    }

    /** A logger that drops everything, used when the log file cannot be opened. */
    public static Diagnostics discarding() {
        return new Diagnostics();
    }

    public Logger logger() {
        return logger;
    }

    @Override
    public void close() {
        for (Handler handler : logger.getHandlers()) {
            handler.close();
            logger.removeHandler(handler);
        }
    }
}
