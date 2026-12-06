package algoduel.log;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;

/**
 * Singleton logger that appends lines to a log file.
 * Only one instance exists, so all threads write to the same file.
 * The file can be changed with -Dalgoduel.log=path (default: logs/algoduel.log).
 */
public final class GameLogger {

    // created once when the class is loaded (thread-safe in Java)
    private static final GameLogger INSTANCE = new GameLogger();

    private final Path file;
    private boolean warned;

    private GameLogger() {
        file = Path.of(System.getProperty("algoduel.log", "logs/algoduel.log"));
    }

    public static GameLogger getInstance() {
        return INSTANCE;
    }

    public Path getFile() {
        return file;
    }

    /** Writes one line: time, thread name and message. A logging problem never stops the program. */
    public synchronized void log(String message) {
        String line = LocalDateTime.now() + " [" + Thread.currentThread().getName() + "] " + message;
        try {
            Path folder = file.toAbsolutePath().getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            if (!warned) { // print the problem only once
                warned = true;
                System.err.println("Cannot write log file: " + e.getMessage());
            }
        }
    }
}
