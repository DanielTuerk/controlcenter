package io.github.danieltuerk.controlcenter;

import io.quarkus.runtime.Quarkus;
import io.quarkus.runtime.annotations.QuarkusMain;

import java.util.List;

@QuarkusMain
public class ControlCenterApplication {

    private static final String HELP = """
            Usage: controlcenter [options]

            Starts the ControlCenter server, open http://localhost:8080/ afterwards.
            The data is stored in the folder .cc in the user home.

            Options:
              -h, --help   show this help and exit
              --repair     repair the Flyway schema history of the database before the start,
                           e.g. after a failed migration or a checksum mismatch.
                           Back up the folder .cc/data first. It doesn't help if the database
                           was migrated by a newer version, start that version instead.
            """;

    public static void main(String... args) {
        List<String> arguments = List.of(args);
        if (arguments.contains("--help") || arguments.contains("-h")) {
            System.out.print(HELP);
            return;
        }
        if (arguments.contains("--repair")) {
            // must be set before Quarkus reads its configuration
            System.setProperty("quarkus.flyway.repair-at-start", "true");
        }
        Quarkus.run(args);
    }
}
