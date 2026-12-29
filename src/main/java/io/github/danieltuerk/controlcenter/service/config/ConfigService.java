package io.github.danieltuerk.controlcenter.service.config;


import io.github.danieltuerk.controlcenter.api.config.ConfigItem;
import io.github.danieltuerk.controlcenter.persist.entity.ConfigValueEntity;
import io.github.danieltuerk.controlcenter.persist.repository.ConfigRepository;
import io.github.danieltuerk.controlcenter.shared.config.ConfigNotAvailableException;
import io.github.danieltuerk.controlcenter.shared.scenario.Route;
import io.github.danieltuerk.controlcenter.shared.train.Train;
import io.quarkus.runtime.Startup;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.Strings;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author Daniel Tuerk
 */
@ApplicationScoped
@Startup
@Slf4j
public class ConfigService {

    private static final String CONSTRUCTION_DEFAULT = "construction.default";
    private static final String HP_0_AFTER_TRAIN_PASS_DELAY_IN_SECONDS = "HP0_AFTER_TRAIN_PASS_DELAY_IN_SECONDS";
    /**
     * Delay to start the {@link Train} for a started {@link Route}.
     */
    private static final String START_TRAIN_DELAY_SECONDS = "START_TRAIN_DELAY_SECONDS";
    /**
     * Delay to wait to finish the {@link Route} for a stopped {@link Train} at {@link Route} end.
     */
    private static final String FINISH_ROUTE_DELAY_SECONDS = "FINISH_ROUTE_DELAY_SECONDS";
    /**
     * Time the end block of a {@link Route} must stay occupied before the {@link Train} is stopped, to ignore short
     * signals of a train entering the block. Must be longer than the release delay of the occupancy detector.
     */
    private static final String END_BLOCK_DEBOUNCE_IN_MILLIS = "END_BLOCK_DEBOUNCE_IN_MILLIS";
    /**
     * Whether trains accelerate and brake step by step.
     */
    private static final String DRIVING_LEVEL_RAMP_ENABLED = "DRIVING_LEVEL_RAMP_ENABLED";
    /**
     * Minimum change of the driving level per step to accelerate or brake a train.
     */
    private static final String DRIVING_LEVEL_RAMP_STEP = "DRIVING_LEVEL_RAMP_STEP";
    /**
     * Time between two steps of the driving level ramp.
     */
    private static final String DRIVING_LEVEL_RAMP_INTERVAL_IN_MILLIS = "DRIVING_LEVEL_RAMP_INTERVAL_IN_MILLIS";
    private static final String DEFAULT_START_DRIVING_LEVEL = "DEFAULT_START_DRIVING_LEVEL";
    private static final String WAIT_FOR_FREE_TACK_TIMEOUT_IN_MINUTES = "WAIT_FOR_FREE_TACK_TIMEOUT_IN_MINUTES";
    /**
     * Maximum number of {@link io.github.danieltuerk.controlcenter.shared.scenario.ScenarioStatisticRun} entries
     * kept per scenario. Older entries beyond this limit are removed by the periodic cleanup.
     */
    private static final String SCENARIO_STATISTIC_MAX_ENTRIES_PER_SCENARIO = "SCENARIO_STATISTIC_MAX_ENTRIES_PER_SCENARIO";

    private final ConfigRepository configRepository;
    private final ConfigMapper configMapper;

    public ConfigService(ConfigRepository configRepository, ConfigMapper configMapper) {
        this.configRepository = configRepository;
        this.configMapper = configMapper;
    }

    public Set<ConfigItem> findAll() {
        return configRepository.listAll().stream()
            .map(configMapper::toDto)
            .collect(Collectors.toSet());
    }

    /**
     * Load the value in its own transaction: the scenario execution calls it from worker threads, which may carry the
     * propagated request context of an already finished REST call, whose session is closed.
     */
    @ActivateRequestContext
    @Transactional
    public String loadValue(String configKey) throws ConfigNotAvailableException {
        return configRepository.findByIdOptional(configKey)
            .orElseThrow(() -> new ConfigNotAvailableException(configKey))
            .value;
    }

    @Transactional
    public void saveValue(String configKey, String value) {
        var configValueEntity = configRepository.findByIdOptional(configKey)
            .orElseGet(() -> {
                var entity = new ConfigValueEntity();
                entity.key = configKey;
                entity.value = value;
                return entity;
            });
        configValueEntity.value = value;
        configRepository.persist(configValueEntity);
    }

    public Optional<Long> getDefaultConstructionId() {
        try {
            final var s = loadValue(CONSTRUCTION_DEFAULT);
            return Optional.ofNullable(Strings.isEmpty(s) ? null : Long.parseLong(s));
        } catch (ConfigNotAvailableException e) {
            log.debug("Config not available: {}", CONSTRUCTION_DEFAULT);
            return Optional.empty();
        }
    }

    public long getHp0AfterTrainPassDelayInSeconds() {
        return Long.parseLong(loadValue(HP_0_AFTER_TRAIN_PASS_DELAY_IN_SECONDS));
    }

    public int getDefaultStartDrivingLevel() {
        return Integer.parseInt(loadValue(DEFAULT_START_DRIVING_LEVEL));
    }

    public long getStartTrainDelaySeconds() {
        return Long.parseLong(loadValue(START_TRAIN_DELAY_SECONDS));
    }

    public long getFinishRouteDelaySeconds() {
        return Long.parseLong(loadValue(FINISH_ROUTE_DELAY_SECONDS));
    }

    public long getEndBlockDebounceInMillis() {
        return Long.parseLong(loadValue(END_BLOCK_DEBOUNCE_IN_MILLIS));
    }

    public boolean isDrivingLevelRampEnabled() {
        return Boolean.parseBoolean(loadValue(DRIVING_LEVEL_RAMP_ENABLED));
    }

    public int getDrivingLevelRampStep() {
        return Integer.parseInt(loadValue(DRIVING_LEVEL_RAMP_STEP));
    }

    public long getDrivingLevelRampIntervalInMillis() {
        return Long.parseLong(loadValue(DRIVING_LEVEL_RAMP_INTERVAL_IN_MILLIS));
    }

    public long getWaitForFreeTackTimeoutInMinutes() {
        return Long.parseLong(loadValue(WAIT_FOR_FREE_TACK_TIMEOUT_IN_MINUTES));
    }

    public int getScenarioStatisticMaxEntriesPerScenario() {
        return Integer.parseInt(loadValue(SCENARIO_STATISTIC_MAX_ENTRIES_PER_SCENARIO));
    }

}
