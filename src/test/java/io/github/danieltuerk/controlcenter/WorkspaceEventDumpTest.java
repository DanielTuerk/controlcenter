package io.github.danieltuerk.controlcenter;

import io.github.danieltuerk.controlcenter.shared.StateEvent;
import io.github.danieltuerk.controlcenter.shared.bus.BusDataEvent;
import io.github.danieltuerk.controlcenter.shared.bus.PlayerEvent;
import io.github.danieltuerk.controlcenter.shared.bus.ProgrammerModeEvent;
import io.github.danieltuerk.controlcenter.shared.bus.RailVoltageEvent;
import io.github.danieltuerk.controlcenter.shared.bus.RecordingEvent;
import io.github.danieltuerk.controlcenter.shared.bus.SystemFormatEvent;
import io.github.danieltuerk.controlcenter.shared.constrution.Construction;
import io.github.danieltuerk.controlcenter.shared.constrution.CurrentConstructionChangeEvent;
import io.github.danieltuerk.controlcenter.shared.device.DeviceConnectionEvent;
import io.github.danieltuerk.controlcenter.shared.device.DeviceInfo;
import io.github.danieltuerk.controlcenter.shared.scenario.RouteStateEvent;
import io.github.danieltuerk.controlcenter.shared.scenario.Scenario;
import io.github.danieltuerk.controlcenter.shared.scenario.ScenarioStateEvent;
import io.github.danieltuerk.controlcenter.shared.station.StationBoardArrivalEvent;
import io.github.danieltuerk.controlcenter.shared.station.StationBoardDepartureEvent;
import io.github.danieltuerk.controlcenter.shared.station.StationBoardEvent;
import io.github.danieltuerk.controlcenter.shared.track.model.BusDataConfiguration;
import io.github.danieltuerk.controlcenter.shared.track.model.Signal;
import io.github.danieltuerk.controlcenter.shared.train.TrainDrivingDirectionEvent;
import io.github.danieltuerk.controlcenter.shared.train.TrainDrivingLevelEvent;
import io.github.danieltuerk.controlcenter.shared.train.TrainFunction;
import io.github.danieltuerk.controlcenter.shared.train.TrainFunctionStateEvent;
import io.github.danieltuerk.controlcenter.shared.train.TrainHornStateEvent;
import io.github.danieltuerk.controlcenter.shared.train.TrainLightStateEvent;
import io.github.danieltuerk.controlcenter.shared.viewer.SignalFunctionStateEvent;
import io.github.danieltuerk.controlcenter.shared.viewer.TrackPartBlockEvent;
import io.github.danieltuerk.controlcenter.shared.viewer.TrackPartStateEvent;
import io.github.danieltuerk.controlcenter.shared.viewer.TrainInBlockEvent;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Every {@link StateEvent} has to survive a round trip through an event dump with the strict mapper of the application.
 */
@QuarkusTest
class WorkspaceEventDumpTest {

    @Inject
    JsonMapper jsonMapper;

    @TempDir
    Path homeDir;

    @Test
    void dumpedEventsCanBeLoadedAgain() {
        var workspace = new Workspace(homeDir, jsonMapper);
        workspace.onStart(null);

        Map<String, Map<String, StateEvent>> events = new LinkedHashMap<>();
        for (StateEvent event : allStateEvents()) {
            events.put(event.getClass().getName(), Map.of(event.getCacheKey(), event));
        }

        var loaded = workspace.loadEventDump(workspace.createEventDump(events));

        assertEquals(events.size(), loaded.entries().size());
        for (var entry : loaded.entries()) {
            assertEquals(
                    jsonMapper.valueToTree(events.get(entry.clazzName())),
                    jsonMapper.valueToTree(entry.events()),
                    entry.clazzName());
        }
    }

    private static List<StateEvent> allStateEvents() {
        var configuration = new BusDataConfiguration(1, 2, 3, true);
        var function = new TrainFunction();
        function.setConfiguration(configuration);
        var deviceInfo = new DeviceInfo();
        deviceInfo.setKey("test");
        deviceInfo.setType(DeviceInfo.DEVICE_TYPE.TEST);
        var stationInfo = new StationBoardEvent.StationInfo(1, "1", "train", "12:00", "info");

        return List.of(
                new BusDataEvent(1, 2, 3),
                new PlayerEvent(PlayerEvent.PLAYER_STATE.START),
                new ProgrammerModeEvent(true),
                new RailVoltageEvent(true),
                new RecordingEvent(RecordingEvent.RECORDING_STATE.STOP, "record"),
                new SystemFormatEvent(null),
                new CurrentConstructionChangeEvent(new Construction()),
                new DeviceConnectionEvent(deviceInfo, true),
                new RouteStateEvent(1L, 2L, null),
                new ScenarioStateEvent(42, Scenario.RUN_STATE.RUNNING),
                new StationBoardArrivalEvent(stationInfo, "source", Instant.EPOCH),
                new StationBoardDepartureEvent(stationInfo, "target", Instant.EPOCH),
                new TrainDrivingDirectionEvent(1, TrainDrivingDirectionEvent.DRIVING_DIRECTION.FORWARD),
                new TrainDrivingLevelEvent(1, 2),
                new TrainFunctionStateEvent(1, function, true),
                new TrainHornStateEvent(1, true),
                new TrainLightStateEvent(1, true),
                new SignalFunctionStateEvent(1, Signal.FUNCTION.HP1),
                new TrackPartBlockEvent(1, true),
                new TrackPartStateEvent(1, configuration, true),
                new TrainInBlockEvent(1, true, 2, null));
    }
}
