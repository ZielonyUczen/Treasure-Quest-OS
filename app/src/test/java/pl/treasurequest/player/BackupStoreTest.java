package pl.treasurequest.player;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

/**
 * TQ-047 atomicity: temp + fsync + verify + rename, previous copy, rollback,
 * no temp leftovers, corrupt current handling.
 */
public class BackupStoreTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private BackupStore store;
    private String pack;

    @Before public void setUp() throws Exception {
        pack = BackupFixtures.normalizedFieldPack();
        store = new BackupStore(folder.getRoot().toPath());
    }

    private String backup(int stage, int keys, long completed) throws Exception {
        return BackupCodec.encode(pack, stage, keys, completed);
    }

    private BackupCodec.Snapshot current() throws Exception {
        return BackupCodec.parse(store.read());
    }

    private Path currentFile() {
        return folder.getRoot().toPath().resolve(BackupStore.CURRENT);
    }

    private Path previousFile() {
        return folder.getRoot().toPath().resolve(BackupStore.PREVIOUS);
    }

    private List<String> names() throws Exception {
        List<String> names = new ArrayList<>();
        try (java.util.stream.Stream<Path> stream = Files.list(folder.getRoot().toPath())) {
            stream.forEach(p -> names.add(p.getFileName().toString()));
        }
        return names;
    }

    private boolean hasTemp() throws Exception {
        for (String name : names()) {
            if (name.endsWith(".tmp")) return true;
        }
        return false;
    }

    @Test public void createThenReadRoundTrip() throws Exception {
        String created = store.create(backup(2, 7, 3));
        BackupCodec.Snapshot snapshot = current();
        assertEquals(2, snapshot.stage);
        assertEquals(7, snapshot.keys);
        assertEquals(3, snapshot.completed);
        assertEquals("Test kopii", snapshot.title());
        assertEquals(created, snapshot.json());
        assertEquals(1, names().size()); // only the current copy, no temp
        assertFalse(hasTemp());
    }

    @Test public void createKeepsPreviousCopy() throws Exception {
        store.create(backup(1, 2, 0));
        store.create(backup(3, 9, 1));
        assertEquals(3, current().stage);
        String previous = new String(Files.readAllBytes(previousFile()), StandardCharsets.UTF_8);
        assertEquals(1, BackupCodec.parse(previous).stage);
        assertEquals(2, names().size());
        assertFalse(hasTemp());
    }

    @Test public void invalidCreateLeavesCurrentUntouched() throws Exception {
        store.create(backup(1, 2, 0));
        BackupException e = assertThrows(BackupException.class,
            () -> store.create(BackupCodec.encode(pack, 9, 0, 0)));
        assertEquals("INVALID_STAGE", e.code);
        assertEquals(1, current().stage);
        assertFalse(hasTemp());
    }

    @Test public void oversizedCreateIsRejectedBeforeWriting() throws Exception {
        store.create(backup(1, 0, 0));
        String huge = "x".repeat(BackupCodec.MAX_BYTES + 10);
        BackupException e = assertThrows(BackupException.class,
            () -> store.create(huge));
        assertEquals("TOO_LARGE", e.code);
        assertEquals(1, current().stage);
        assertFalse(hasTemp());
    }

    @Test public void corruptCurrentIsRejectedOnReadAndNotUsedAsPrevious() throws Exception {
        store.create(backup(1, 0, 0));
        store.create(backup(2, 1, 0)); // previous = stage 1
        Files.write(currentFile(), "nie-jest-jsonem".getBytes(StandardCharsets.UTF_8));

        BackupException e = assertThrows(BackupException.class, () -> store.read());
        assertEquals("INVALID_JSON", e.code);

        String previous = new String(Files.readAllBytes(previousFile()), StandardCharsets.UTF_8);
        assertEquals(1, BackupCodec.parse(previous).stage);
    }

    @Test public void createReplacesCorruptCurrent() throws Exception {
        store.create(backup(1, 0, 0));
        Files.write(currentFile(), "uszkodzony".getBytes(StandardCharsets.UTF_8));

        String created = store.create(backup(4, 5, 2));
        assertEquals(4, current().stage);
        assertEquals(created, current().json());
        assertFalse(hasTemp());
    }

    @Test public void restoreSwapsAndReturnsReplacedCopy() throws Exception {
        store.create(backup(1, 2, 0));
        String previous = store.restore(backup(4, 8, 3));
        assertNotNull(previous);
        assertEquals(1, BackupCodec.parse(previous).stage);
        assertEquals(4, current().stage);
        assertEquals(8, current().keys);
        assertEquals(3, current().completed);
        assertFalse(hasTemp());
    }

    @Test public void restoreRejectsInvalidCandidateAndKeepsCurrent() throws Exception {
        store.create(backup(1, 2, 0));
        BackupException e = assertThrows(BackupException.class,
            () -> store.restore(BackupCodec.encode(pack, 7, 0, 0)));
        assertEquals("INVALID_STAGE", e.code);
        assertEquals(1, current().stage);
        assertFalse(hasTemp());
    }

    @Test public void restoreRejectsOversizedCandidate() throws Exception {
        store.create(backup(1, 0, 0));
        String huge = "x".repeat(BackupCodec.MAX_BYTES + 10);
        BackupException e = assertThrows(BackupException.class,
            () -> store.restore(huge));
        assertEquals("TOO_LARGE", e.code);
        assertEquals(1, current().stage);
    }

    @Test public void readWithoutBackupThrows() throws Exception {
        BackupStore empty = new BackupStore(folder.getRoot().toPath().resolve("empty"));
        BackupException e = assertThrows(BackupException.class, () -> empty.read());
        assertEquals("NO_BACKUP", e.code);
    }

    @Test public void rollbackWhenPreviousCannotBeRemoved() throws Exception {
        store.create(backup(1, 0, 0));
        Files.createDirectories(previousFile());
        Files.write(previousFile().resolve("keep"), "x".getBytes(StandardCharsets.UTF_8));

        BackupException e = assertThrows(BackupException.class,
            () -> store.create(backup(2, 0, 0)));
        assertEquals("WRITE_FAILED", e.code);
        assertEquals(1, current().stage);
        assertFalse(hasTemp());
    }

    @Test public void restoreLeavesNoTempFiles() throws Exception {
        store.create(backup(0, 0, 0));
        store.restore(backup(3, 4, 4));
        List<String> names = names();
        assertTrue(names.contains(BackupStore.CURRENT));
        assertTrue(names.contains(BackupStore.PREVIOUS));
        for (String name : names) {
            assertFalse("temp file left: " + name, name.endsWith(".tmp"));
        }
    }
}