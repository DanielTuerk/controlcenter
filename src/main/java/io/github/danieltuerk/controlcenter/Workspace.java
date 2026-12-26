package io.github.danieltuerk.controlcenter;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import io.github.danieltuerk.controlcenter.shared.StateEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@ApplicationScoped
public class Workspace {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final String RECORD_PREFIX = "record";
    private static final String BUS_DUMP_PREFIX = "bus";
    private static final String EVENT_DUMP_PREFIX = "event";

    public record BusDump(byte[] bus0Data, byte[] bus1Data) {
    }

    public record EventDump(List<DumpEntry> entries) {
        public record DumpEntry(String clazzName, Map<String, StateEvent> events) {
        }
    }

    private final Path dumpFolder;
    @Getter
    private final Path recordFolder;

    private final JsonMapper jsonMapper;

    public Workspace(@ConfigProperty(name = "home.dir") Path homeDir, JsonMapper jsonMapper) {
        dumpFolder = Path.of(homeDir + "/dump");
        recordFolder = Path.of(homeDir + "/record");
        this.jsonMapper = jsonMapper;
    }

    void onStart(@Observes StartupEvent event) {
        createPath(dumpFolder);
        createPath(recordFolder);
    }

    private void createPath(Path path) {
        try {
            Files.createDirectories(path);
        } catch (IOException e) {
            throw new IllegalStateException("Could not create home directory: " + path, e);
        }
    }

    private String createDump(String prefix, Object dump) {
        Path jsonFile = dumpFolder.resolve(
                createFileName(prefix));

        try {
            jsonMapper.writeValue(jsonFile, dump);
            return jsonFile.getFileName().toString();
        } catch (JacksonException e) {
            log.error("Could not write dump file: {}", jsonFile, e);
            throw new RuntimeException(e);
        }
    }

    private static String createFileName(String prefix) {
        return ("%s_%s.json").formatted(prefix, LocalDateTime.now().format(DATE_TIME_FORMATTER));
    }

    private List<String> listDumps(String prefix) {
        try (Stream<Path> paths = Files.list(dumpFolder)) {
            return paths
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.startsWith(prefix) && name.endsWith(".json"))
                    .sorted(Comparator.reverseOrder())
                    .toList();
        } catch (IOException e) {
            log.error("Could not list dump files with prefix '{}' in: {}", prefix, dumpFolder, e);
            throw new RuntimeException(e);
        }
    }

    public String createBusDump(BusDump busDump) {
        return createDump(BUS_DUMP_PREFIX, busDump);
    }

    public List<String> listBusDumps() {
        return listDumps(BUS_DUMP_PREFIX);
    }

    public BusDump loadBusDump(String busDumpFile) {
        checkFileName(busDumpFile);

        Path jsonFile = dumpFolder.resolve(busDumpFile);
        try {
            return jsonMapper.readValue(jsonFile, BusDump.class);
        } catch (JacksonException e) {
            log.error("Could not read bus dump file: {}", jsonFile, e);
            throw new RuntimeException(e);
        }
    }

    public String createEventDump(Map<String, Map<String, StateEvent>> events) {
        return createDump(EVENT_DUMP_PREFIX, new EventDump(events.entrySet().stream()
                .map(x -> new EventDump.DumpEntry(x.getKey(), x.getValue())).toList()));
    }

    public List<String> listEventDumps() {
        return listDumps(EVENT_DUMP_PREFIX);
    }

    public EventDump loadEventDump(String eventDumpFile) {
        checkFileName(eventDumpFile);
        Path jsonFile = dumpFolder.resolve(eventDumpFile);
        try {
            RawEventDump rawEventDump = jsonMapper.readValue(jsonFile, RawEventDump.class);

            List<EventDump.DumpEntry> entries = new ArrayList<>();
            for (RawDumpEntry rawEntry : rawEventDump.entries()) {
                Class<?> eventClass = Class.forName(rawEntry.clazzName());
                Map<String, StateEvent> events = new LinkedHashMap<>();
                for (Map.Entry<String, Object> rawEvent : rawEntry.events().entrySet()) {
                    events.put(rawEvent.getKey(), (StateEvent) jsonMapper.convertValue(rawEvent.getValue(), eventClass));
                }
                entries.add(new EventDump.DumpEntry(rawEntry.clazzName(), events));
            }
            return new EventDump(entries);
        } catch (JacksonException | ClassNotFoundException e) {
            log.error("Could not read event dump file: {}", jsonFile, e);
            throw new RuntimeException(e);
        }
    }

    public List<String> listRecords() {
        try (Stream<Path> stream = Files.list(recordFolder)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().startsWith(RECORD_PREFIX))
                    .map(path -> path.getFileName().toString())
                    .collect(Collectors.toList());
        } catch (IOException e) {
            log.error("check files of records", e);
        }
        return List.of();
    }

    public Optional<Path> recordByFileName(String fileName) {
        try (Stream<Path> stream = Files.list(recordFolder)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(x -> x.getFileName().toString().equals(fileName))
                    .findFirst();
        } catch (IOException e) {
            log.error("check files of records", e);
        }
        return Optional.empty();
    }

    private static void checkFileName(String eventDumpFile) {
        if (eventDumpFile.contains("..") || eventDumpFile.contains("/") || eventDumpFile.contains("\\")) {
            throw new IllegalArgumentException("Invalid filename");
        }
    }

    private record RawDumpEntry(String clazzName, Map<String, Object> events) {
    }

    private record RawEventDump(List<RawDumpEntry> entries) {
    }

}
