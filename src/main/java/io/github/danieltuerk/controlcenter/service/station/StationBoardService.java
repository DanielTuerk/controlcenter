package io.github.danieltuerk.controlcenter.service.station;

import io.github.danieltuerk.controlcenter.EventBroadcaster;
import io.github.danieltuerk.controlcenter.service.constrution.ConstructionService;
import io.github.danieltuerk.controlcenter.service.scenario.ScenarioManager;
import io.github.danieltuerk.controlcenter.service.scenario.statistic.ScenarioStatisticManager;
import io.github.danieltuerk.controlcenter.service.track.TrackDataProvider;
import io.github.danieltuerk.controlcenter.shared.constrution.Construction;
import io.github.danieltuerk.controlcenter.shared.scenario.Route;
import io.github.danieltuerk.controlcenter.shared.scenario.RouteStateEvent;
import io.github.danieltuerk.controlcenter.shared.scenario.Scenario;
import io.github.danieltuerk.controlcenter.shared.scenario.ScenarioScheduleEvent;
import io.github.danieltuerk.controlcenter.shared.scenario.ScenarioStateEvent;
import io.github.danieltuerk.controlcenter.shared.scenario.ScenariosChangedEvent;
import io.github.danieltuerk.controlcenter.shared.station.Station;
import io.github.danieltuerk.controlcenter.shared.station.StationBoardArrivalEvent;
import io.github.danieltuerk.controlcenter.shared.station.StationBoardDepartureEvent;
import io.github.danieltuerk.controlcenter.shared.station.StationBoardEvent;
import io.github.danieltuerk.controlcenter.shared.station.StationDataChangedEvent;
import io.github.danieltuerk.controlcenter.shared.station.StationPlatform;
import io.vertx.core.Context;
import io.vertx.core.Vertx;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import lombok.extern.slf4j.Slf4j;
import org.quartz.CronExpression;

import java.text.ParseException;
import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

@Slf4j
@ApplicationScoped
public class StationBoardService {

    private final Map<Long, LocalTime> scenarioStartTimes = new ConcurrentHashMap<>();
    private final Map<Long, ScenarioPlatform> scenarioIdToPlatform = new ConcurrentHashMap<>();

    public record ScenarioPlatform(Set<StationPlatform> departurePlatforms,
                                   Set<StationPlatform> arrivalPlatforms) {

    }

    private final ScenarioManager scenarioManager;
    private final TrackDataProvider trackDataProvider;
    private final ConstructionService constructionService;
    private final StationManager stationManager;
    private final EventBroadcaster eventBroadcaster;
    private final StationBoardEventFactory<StationBoardDepartureEvent> departureEventFactory;
    private final StationBoardEventFactory<StationBoardArrivalEvent> arrivalEventFactory;
    private final Vertx vertx;

    public StationBoardService(ScenarioManager scenarioManager, TrackDataProvider trackDataProvider,
                               ConstructionService constructionService, StationManager stationManager,
                               EventBroadcaster eventBroadcaster, ScenarioStatisticManager scenarioStatisticManager,
                               Vertx vertx) {
        this.scenarioManager = scenarioManager;
        this.trackDataProvider = trackDataProvider;
        this.constructionService = constructionService;
        this.stationManager = stationManager;
        this.eventBroadcaster = eventBroadcaster;
        this.departureEventFactory = new StationBoardEventFactory.DepartureEventFactory();
        this.arrivalEventFactory = new StationBoardEventFactory.ArrivalEventFactory(scenarioStatisticManager);
        this.vertx = vertx;
    }

    /**
     * Runs the given action, offloading it to a worker thread when called from a Vert.x event loop thread,
     * since the scenario/station lookups below block on cached data and must not run there.
     */
    private void runBlockingSafe(Runnable action) {
        if (Context.isOnEventLoopThread()) {
            vertx.executeBlocking(() -> {
                action.run();
                return null;
            }, false).onFailure(e -> log.error("failed to process station board update", e));
        } else {
            action.run();
        }
    }

    public void onScenariosChangedEventChanged(@Observes ScenariosChangedEvent event) {
        runBlockingSafe(this::init);
    }

    public void onStationDataChangedEventChanged(@Observes StationDataChangedEvent event) {
        runBlockingSafe(this::init);
    }

    private void init() {
        final var scenarios = scenarioManager.getScenarios();
        final var stations = stationManager.load();

        scenarios.forEach(scenario -> {
            if (scenario.getRouteSequences().isEmpty()) {
                log.debug("skipping scenario without route sequences: {}", scenario.getId());
                return;
            }

            try {
                final var start = scenario.getRouteSequences().getFirst().getRoute().getStart();
                final var end = trackDataProvider.findBlockStraightOfTrackBlock(
                                constructionService.getCurrentConstruction()
                                        .map(Construction::getId)
                                        .orElseThrow(() -> new IllegalArgumentException("no current construction")),
                                scenario.getRouteSequences().getLast().getRoute().getEnd())
                        .orElseThrow(() -> new IllegalArgumentException("no end for route"));

                var departurePlatforms = stations.stream()
                        .flatMap(station -> station.getPlatforms().stream())
                        .filter(stationPlatform -> stationPlatform.getBlockStraights().contains(start))
                        .collect(Collectors.toSet());

                var arrivalPlatforms = stations.stream()
                        .flatMap(station -> station.getPlatforms().stream())
                        .filter(stationPlatform -> stationPlatform.getBlockStraights().contains(end))
                        .collect(Collectors.toSet());

                scenarioIdToPlatform.put(scenario.getId(), new ScenarioPlatform(departurePlatforms, arrivalPlatforms));
            } catch (IllegalArgumentException e) {
                log.warn("skipping scenario {} for station board: {}", scenario.getId(), e.getMessage());
            }
        });
    }

    public void onScenarioScheduleEventChanged(@Observes ScenarioScheduleEvent event) {
        if (!event.on()) {
            runBlockingSafe(() -> {
                final var scenarioId = event.scenarioId();
                final var scenarioById = scenarioManager.getScenarioById(scenarioId)
                        .orElseThrow(() -> new IllegalArgumentException("no scenario for id: " + scenarioId));
                final var train = scenarioById.getTrain().getName();
                final var scheduledStartTime = timeFromCron(scenarioById.getCron());

                fireCancelledEvents(scenarioById, train, scheduledStartTime);
            });
        }
    }

    private String arrivalStationsOfScenario(Scenario scenario) {
        final var end = trackDataProvider.findBlockStraightOfTrackBlock(
                        constructionService.getCurrentConstruction()
                                .map(Construction::getId)
                                .orElseThrow(() -> new IllegalArgumentException("no current construction")),
                        scenario.getRouteSequences().getLast().getRoute().getEnd())
                .orElseThrow(() -> new IllegalArgumentException("no end for route"));

        return stationManager.load().stream()
                .flatMap(station -> station.getPlatforms().stream())
                .filter(stationPlatform -> stationPlatform.getBlockStraights().contains(end))
                .flatMap(x -> stationManager.getByPlatform(x).stream()
                        .map(Station::getName))
                .collect(Collectors.joining(", "));
    }

    private String departureStationsOfScenario(Scenario scenario) {
        final var start = scenario.getRouteSequences().getFirst().getRoute().getStart();
        return stationManager.load().stream()
                .filter(station -> station.getPlatforms().stream()
                        .anyMatch(platform -> platform.getBlockStraights().contains(start)))
                .map(Station::getName)
                .collect(Collectors.joining(", "));
    }

    public void onScenarioStateEventChanged(@Observes ScenarioStateEvent event) {
        if (!scenarioIdToPlatform.containsKey(event.getItemId())) return;

        runBlockingSafe(() -> handleScenarioStateEvent(event));
    }

    private void handleScenarioStateEvent(ScenarioStateEvent event) {
        final var scenarioById = scenarioManager.getScenarioById(event.getItemId())
                .orElseThrow(() -> new IllegalArgumentException("no scenario for id: " + event.getItemId()));
        final var train = scenarioById.getTrain().getName();

        switch (event.getState()) {
            case NONE, PAUSED -> {
            }
            case SCHEDULED -> {
                final var scheduledStartTime = timeFromCron(scenarioById.getCron());
                scenarioStartTimes.put(scenarioById.getId(), scheduledStartTime);

                fireStationBoardEvents(scenarioById, scenarioIdToPlatform.get(event.itemId).departurePlatforms(),
                        train, scheduledStartTime, arrivalStationsOfScenario(scenarioById), departureEventFactory, "");
                fireStationBoardEvents(scenarioById, scenarioIdToPlatform.get(event.itemId).arrivalPlatforms(),
                        train, scheduledStartTime, departureStationsOfScenario(scenarioById), arrivalEventFactory, "");
            }
            case RUNNING -> {
                if (!scenarioStartTimes.containsKey(scenarioById.getId())) {
                    scenarioStartTimes.put(scenarioById.getId(), LocalTime.now());
                }

                var startTime = scenarioStartTimes.get(scenarioById.getId());

                fireStationBoardEvents(scenarioById, scenarioIdToPlatform.get(event.itemId).departurePlatforms(),
                        train, startTime, arrivalStationsOfScenario(scenarioById), departureEventFactory, informationByStart(startTime));
                fireStationBoardEvents(scenarioById, scenarioIdToPlatform.get(event.itemId).arrivalPlatforms(),
                        train, startTime, departureStationsOfScenario(scenarioById), arrivalEventFactory, informationByStart(startTime));
            }
            case STOPPED, FAILED -> {
                var startTime = scenarioStartTimes.get(scenarioById.getId());
                fireCancelledEvents(scenarioById, train, startTime);

                scenarioStartTimes.remove(scenarioById.getId());
            }
            case SUCCESS -> scenarioStartTimes.remove(scenarioById.getId());
        }
    }

    private String informationByStart(LocalTime startTime) {
        return delayText(Duration.between(startTime, LocalTime.now()));
    }

    static String delayText(Duration delay) {
        final var seconds = delay.getSeconds();
        if (seconds >= 60) {
            return "Delayed by " + delay.toMinutes() + " min";
        }
        if (seconds > 30) {
            return "Delayed";
        } else return "";
    }

    public void onRouteStateEventChanged(@Observes RouteStateEvent event) {
        if (Objects.requireNonNull(event.state()) == Route.ROUTE_RUN_STATE.RUNNING) {
            // send station event for the arrival station by the running scenario by each route to get a delay calculated
            final var scenarioId = event.scenarioId();
            if (scenarioStartTimes.containsKey(scenarioId)) {
                runBlockingSafe(() -> {
                    final var startTime = scenarioStartTimes.get(scenarioId);
                    scenarioManager.getScenarioById(scenarioId).ifPresent(scenario -> {
                        final var train = scenario.getTrain().getName();
                        fireStationBoardEvents(scenario, scenarioIdToPlatform.get(scenarioId).arrivalPlatforms(),
                                train, startTime, departureStationsOfScenario(scenario), arrivalEventFactory, informationByStart(startTime));
                    });
                });
            }
        }
    }

    private void fireCancelledEvents(Scenario scenario, String train, LocalTime startTime) {
        final var platforms = scenarioIdToPlatform.get(scenario.getId());
        final var targets = arrivalStationsOfScenario(scenario);
        final var sources = departureStationsOfScenario(scenario);

        forEachStation(platforms.departurePlatforms(), (stationId, platformName) -> eventBroadcaster.fireEvent(
                departureEventFactory.createCancelled(scenario, stationId, platformName, train, startTime, targets)));
        forEachStation(platforms.arrivalPlatforms(), (stationId, platformName) -> eventBroadcaster.fireEvent(
                arrivalEventFactory.createCancelled(scenario, stationId, platformName, train, startTime, sources)));
    }

    private void fireStationBoardEvents(Scenario scenario, Set<StationPlatform> platforms, String train,
                                        LocalTime time, String targetStation,
                                        StationBoardEventFactory<? extends StationBoardEvent> eventFactory, String information) {
        forEachStation(platforms, (stationId, platformName) -> eventBroadcaster.fireEvent(
                eventFactory.create(scenario, stationId, platformName, train, time, targetStation, information)));
    }

    private void forEachStation(Set<StationPlatform> platforms, BiConsumer<Long, String> action) {
        platforms.forEach(platform ->
                stationManager.load().stream()
                        .filter(station -> station.getPlatforms().stream()
                                .anyMatch(p -> Objects.equals(p.getId(), platform.getId())))
                        .findFirst()
                        .ifPresent(station -> action.accept(station.getId(), platform.getName()))
        );
    }

    private LocalTime timeFromCron(String cron) {
        try {
            final var nextFireTime = new CronExpression(cron).getNextValidTimeAfter(new Date());
            if (nextFireTime == null) {
                throw new IllegalStateException("cannot parse cron: " + cron);
            }
            return nextFireTime.toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
        } catch (ParseException e) {
            log.warn("invalid cron expression: {}", cron, e);
            throw new IllegalStateException("cannot parse cron: " + cron);
        }
    }

}
