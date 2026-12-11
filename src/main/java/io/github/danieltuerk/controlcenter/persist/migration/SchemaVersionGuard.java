package io.github.danieltuerk.controlcenter.persist.migration;

import lombok.extern.slf4j.Slf4j;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationState;
import org.flywaydb.core.api.callback.Callback;
import org.flywaydb.core.api.callback.Context;
import org.flywaydb.core.api.callback.Event;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Aborts the startup if the database was migrated by a newer version of the application.
 * <p>
 * Runs before the validation of a migration and before a repair. A repair must not run in this case: it would only mark
 * the unknown migrations as deleted without reverting the schema changes, so the newer version would apply them a
 * second time and fail.
 */
@Slf4j
public class SchemaVersionGuard implements Callback {

    @Override
    public boolean supports(Event event, Context context) {
        return event == Event.BEFORE_VALIDATE || event == Event.BEFORE_REPAIR;
    }

    @Override
    public boolean canHandleInTransaction(Event event, Context context) {
        return true;
    }

    @Override
    public void handle(Event event, Context context) {
        var configuration = context.getConfiguration();
        var flyway = Flyway.configure(configuration.getClassLoader())
                .configuration(configuration)
                .callbacks(new Callback[0])
                .load();

        String unknownVersions = Arrays.stream(flyway.info().all())
                .filter(migration -> migration.getState() == MigrationState.FUTURE_SUCCESS
                        || migration.getState() == MigrationState.FUTURE_FAILED)
                .map(migration -> migration.getVersion().getVersion())
                .collect(Collectors.joining(", "));

        if (!unknownVersions.isEmpty()) {
            String message = ("This version of ControlCenter is too old for the database: it contains the unknown "
                    + "migrations %s. The database was not changed. Start the newer version of ControlCenter again. "
                    + "--repair can't fix this.").formatted(unknownVersions);
            log.error(message);
            throw new IllegalStateException(message);
        }
    }

    @Override
    public String getCallbackName() {
        return SchemaVersionGuard.class.getSimpleName();
    }
}
