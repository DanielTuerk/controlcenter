package io.github.danieltuerk.controlcenter.persist.migration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchemaVersionGuardTest {

    @TempDir
    Path tempDir;

    private final String url = "jdbc:h2:mem:%s;DB_CLOSE_DELAY=-1".formatted(UUID.randomUUID());

    private Flyway oldVersion;
    private Flyway newVersion;

    @BeforeEach
    void setUp() throws IOException {
        Path oldMigrations = Files.createDirectory(tempDir.resolve("old"));
        Path newMigrations = Files.createDirectory(tempDir.resolve("new"));
        for (Path folder : new Path[]{oldMigrations, newMigrations}) {
            Files.writeString(folder.resolve("V1__first.sql"), "CREATE TABLE T_FIRST (id bigint);");
        }
        Files.writeString(newMigrations.resolve("V2__second.sql"), "CREATE TABLE T_SECOND (id bigint);");

        oldVersion = flyway(oldMigrations);
        newVersion = flyway(newMigrations);
    }

    @Test
    void migrateAndRepairOnOwnSchema() {
        assertDoesNotThrow(() -> oldVersion.migrate());
        assertDoesNotThrow(() -> newVersion.migrate());
        assertDoesNotThrow(() -> newVersion.repair());
    }

    @Test
    void abortMigrateOnNewerSchema() {
        newVersion.migrate();

        assertTooOld(assertThrows(Exception.class, () -> oldVersion.migrate()));
    }

    @Test
    void abortRepairOnNewerSchemaWithoutChangingTheHistory() {
        newVersion.migrate();
        int historySize = newVersion.info().applied().length;

        assertTooOld(assertThrows(Exception.class, () -> oldVersion.repair()));
        assertTrue(newVersion.info().applied().length == historySize);
        assertDoesNotThrow(() -> newVersion.migrate());
    }

    private Flyway flyway(Path migrations) {
        return Flyway.configure()
                .dataSource(url, "sa", "")
                .locations("filesystem:" + migrations)
                .callbacks(new SchemaVersionGuard())
                .load();
    }

    private static void assertTooOld(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause.getMessage() != null && cause.getMessage().contains("too old for the database")) {
                return;
            }
        }
        throw new AssertionError("Unexpected exception", exception);
    }
}
