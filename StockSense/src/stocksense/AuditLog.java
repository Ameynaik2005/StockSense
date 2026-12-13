package stocksense;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Appends one line per action to activity.log.
 * The method is synchronized because several threads (menu, auto-save)
 * may write to the log at the same time.
 */
public final class AuditLog {

    private static final Path LOG_FILE = Paths.get("activity.log");
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private AuditLog() {
    }

    public static synchronized void log(String message) {
        String line = LocalDateTime.now().format(FORMAT) + " | " + message + System.lineSeparator();
        try {
            Files.write(LOG_FILE, line.getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("  Warning: could not write activity log: " + e.getMessage());
        }
    }
}
