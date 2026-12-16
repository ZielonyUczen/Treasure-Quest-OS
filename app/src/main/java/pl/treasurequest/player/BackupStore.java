package pl.treasurequest.player;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/**
 * Atomic file store for {@link BackupCodec} envelopes, in app-private storage.
 *
 * <p>Files (all verified before they become the active copy):
 * <ul>
 *   <li>{@code backup-current.json} - the last committed backup;</li>
 *   <li>{@code backup-previous.json} - the copy that was current before it;</li>
 *   <li>{@code backup-*.tmp} - write buffer, removed on every exit path.</li>
 * </ul>
 *
 * <p>Commit order: write temp → flush (fsync) → verify temp → move current to
 * previous (atomic) → move temp to current (atomic) → read back and compare.
 * Any failure rolls the previous copy back to current and leaves no temp file.
 * A corrupt/garbage current is replaced instead of being kept as rollback data.
 *
 * <p>Known limits: the directory entry itself is not fsynced (Android does not
 * expose a portable directory fsync), so a hard power loss in the millisecond
 * window between the two renames can leave only {@code backup-previous.json};
 * the next write repairs it. File data is not encrypted (see P7.3: local data
 * is not encrypted by the application); the store relies on device storage and
 * {@code android:allowBackup="false"}.
 */
final class BackupStore {
    static final String CURRENT = "backup-current.json";
    static final String PREVIOUS = "backup-previous.json";

    private final Path dir;

    BackupStore(Path dir) throws IOException {
        this.dir = Files.createDirectories(dir).toAbsolutePath();
    }

    /** Commits {@code payload} and returns the canonical envelope that is now current. */
    String create(String payload) throws BackupException {
        String canonical = BackupCodec.parse(payload).json();
        commit(canonical);
        return canonical;
    }

    /** Returns the canonical envelope of the current copy. */
    String read() throws BackupException {
        Path current = dir.resolve(CURRENT);
        if (!Files.isRegularFile(current)) {
            throw new BackupException("NO_BACKUP", "Brak kopii zapasowej w urządzeniu.");
        }
        return readCanonical(current);
    }

    /**
     * Commits {@code candidate} after full validation and returns the canonical
     * envelope it replaces, or null when there was no previous copy.
     */
    String restore(String candidate) throws BackupException {
        String canonical = BackupCodec.parse(candidate).json();
        return commit(canonical);
    }

    private String commit(String canonical) throws BackupException {

        Path tmp = null;
        Path current = dir.resolve(CURRENT);
        Path previous = dir.resolve(PREVIOUS);
        boolean movedCurrent = false;
        boolean staged = false;
        try {
            tmp = Files.createTempFile(dir, "backup-", ".tmp");
            writeAndFlush(tmp, canonical.getBytes(StandardCharsets.UTF_8));
            verifyEquals(tmp, canonical);

            boolean usableCurrent = false;
            if (Files.exists(current)) {
                try {
                    readCanonical(current);
                    usableCurrent = true;
                } catch (BackupException e) {
                    deleteQuietly(current); // garbage from an interrupted older write
                }
            }
            if (usableCurrent) {
                if (Files.exists(previous)) Files.deleteIfExists(previous);
                Files.move(current, previous, StandardCopyOption.ATOMIC_MOVE);
                movedCurrent = true;
            }
            Files.move(tmp, current, StandardCopyOption.ATOMIC_MOVE);
            tmp = null;
            staged = true;
            verifyEquals(current, canonical);
            return movedCurrent ? readQuietly(previous) : null;
        } catch (IOException e) {
            rollback(tmp, current, previous, movedCurrent, staged);
            throw new BackupException("WRITE_FAILED", "Nie udało się zapisać kopii: " + safe(e.getMessage()));
        } finally {
            deleteQuietly(tmp);
        }
    }

    private static void rollback(Path tmp, Path current, Path previous,
                                boolean movedCurrent, boolean staged) {
        deleteQuietly(tmp);
        if (staged) {
            // new copy is in place but failed verification: never keep it
            deleteQuietly(current);
            if (Files.exists(previous)) {
                try {
                    Files.move(previous, current, StandardCopyOption.ATOMIC_MOVE);
                } catch (IOException ignored) {
                    // last good copy stays in backup-previous.json for manual recovery
                }
            }
        } else if (movedCurrent && !Files.exists(current) && Files.exists(previous)) {
            try {
                Files.move(previous, current, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException ignored) {
                // last good copy stays in backup-previous.json for manual recovery
            }
        }
    }

    private static String readCanonical(Path file) throws BackupException {
        try {
            long size = Files.size(file);
            if (size <= 0 || size > BackupCodec.MAX_BYTES) {
                throw new BackupException("TOO_LARGE", "Plik kopii ma nieprawidłowy rozmiar (" + size + " bajtów).");
            }
            String raw = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            return BackupCodec.parse(raw).json();
        } catch (IOException e) {
            throw new BackupException("READ_FAILED", "Nie można odczytać kopii: " + safe(e.getMessage()));
        }
    }

    private static void verifyEquals(Path file, String canonical) throws BackupException {
        String actual;
        try {
            actual = readCanonical(file);
        } catch (BackupException e) {
            throw new BackupException("VERIFY_FAILED", "Kopia po zapisie nie jest poprawna: " + e.getMessage());
        }
        if (!actual.equals(canonical)) {
            throw new BackupException("VERIFY_FAILED", "Kopia po zapisie nie zgadza się z zapisanym stanem.");
        }
    }

    private static String readQuietly(Path file) {
        try {
            return readCanonical(file);
        } catch (BackupException e) {
            return null;
        }
    }

    private static void writeAndFlush(Path file, byte[] data) throws IOException {
        try (FileChannel channel = FileChannel.open(file,
                StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
            ByteBuffer buffer = ByteBuffer.wrap(data);
            while (buffer.hasRemaining()) {
                channel.write(buffer);
            }
            channel.force(true);
        }
    }

    private static void deleteQuietly(Path file) {
        if (file == null) return;
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // best effort; a leftover tmp never becomes current
        }
    }

    private static String safe(String message) {
        return message == null ? "nieznany błąd" : message.replace("\n", " ").substring(0, Math.min(message.length(), 200));
    }
}