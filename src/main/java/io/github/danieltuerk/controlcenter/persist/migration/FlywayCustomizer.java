package io.github.danieltuerk.controlcenter.persist.migration;

import io.quarkus.flyway.FlywayConfigurationCustomizer;
import jakarta.enterprise.context.ApplicationScoped;
import org.flywaydb.core.api.callback.Callback;
import org.flywaydb.core.api.configuration.FluentConfiguration;

import java.util.stream.Stream;

@ApplicationScoped
public class FlywayCustomizer implements FlywayConfigurationCustomizer {

    @Override
    public void customize(FluentConfiguration configuration) {
        configuration.callbacks(Stream.concat(
                        Stream.of(configuration.getCallbacks()),
                        Stream.of(new SchemaVersionGuard()))
                .toArray(Callback[]::new));
    }
}
