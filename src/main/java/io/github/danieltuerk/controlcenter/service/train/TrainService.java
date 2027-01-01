package io.github.danieltuerk.controlcenter.service.train;

import io.github.danieltuerk.controlcenter.EventBroadcaster;
import io.github.danieltuerk.controlcenter.shared.train.Train;
import io.github.danieltuerk.controlcenter.shared.train.TrainDataChangedEvent;
import io.github.danieltuerk.controlcenter.shared.train.TrainDrivingDirectionEvent;
import io.github.danieltuerk.controlcenter.shared.train.TrainDrivingLevelEvent;
import io.github.danieltuerk.controlcenter.shared.train.TrainFunction;
import io.github.danieltuerk.controlcenter.shared.train.TrainFunctionStateEvent;
import io.github.danieltuerk.controlcenter.shared.train.TrainHornStateEvent;
import io.github.danieltuerk.controlcenter.shared.train.TrainInstance;
import io.github.danieltuerk.controlcenter.shared.train.TrainLightStateEvent;
import io.github.danieltuerk.selectrix4java.device.Device;
import io.github.danieltuerk.selectrix4java.device.DeviceAccessException;
import io.github.danieltuerk.selectrix4java.device.DeviceConnectionListener;
import io.github.danieltuerk.selectrix4java.device.DeviceManager;
import io.github.danieltuerk.selectrix4java.train.TrainDataListener;
import io.github.danieltuerk.selectrix4java.train.TrainModule;
import io.quarkus.runtime.Startup;
import io.smallrye.common.annotation.Blocking;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import lombok.extern.slf4j.Slf4j;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Implementation of the {@link TrainService}.
 */
@Slf4j
@Blocking
@Startup
@ApplicationScoped
public class TrainService {

    private final TrainManager trainManager;
    private final DeviceManager deviceManager;
    private final EventBroadcaster eventBroadcaster;
    private final List<TrainInstance> trainInstances;
    private final TrainDrivingLevelControl drivingLevelControl;

    @Inject
    public TrainService(TrainManager trainManager, DeviceManager deviceManager, EventBroadcaster eventBroadcaster,
                        TrainDrivingLevelControl drivingLevelControl) {
        this.drivingLevelControl = drivingLevelControl;
        this.trainManager = trainManager;
        this.deviceManager = deviceManager;
        this.eventBroadcaster = eventBroadcaster;

        trainInstances = trainManager.load().stream()
            .map(TrainInstance::of)
            .sorted(Comparator.comparing(x -> x.train().getName()))
            .collect(Collectors.toList());

        deviceManager.addDeviceConnectionListener(new DeviceConnectionListener() {
            @Override
            public void connected(Device device) {
                trainInstances.forEach(trainInstance -> {
                    try {
                        // TODO re-register or add/remove for changes trains are missing
                        reregisterConsumer(trainInstance, deviceManager);
                    } catch (DeviceAccessException e) {
                        log.error("can't register consumer for train {}", trainInstance.train(), e);
                    }
                });
            }

            @Override
            public void disconnected(Device device) {
                // TODO remove all listeners
                drivingLevelControl.reset();
            }
        });
    }

    public TrainInstance trainInstanceByTrain(Train train) {
        return trainInstances.stream().filter(trainInstance -> trainInstance.train().getId().equals(train.getId())).findFirst()
            .orElseThrow(() -> new NotFoundException("no train instance for train %d exists".formatted(train.getId())));
    }

    public void onTrainDataChanged(@Observes TrainDataChangedEvent event) {
        log.info("Train data changed for ID: {}, refreshing service state...", event.trainId());

        trainManager.getById(event.trainId())
            .ifPresentOrElse(train -> {
                log.info("Train data found for ID: {}, refreshing train instance...", event.trainId());
                var updatedInstance = TrainInstance.of(train);
                trainInstances.removeIf(instance -> instance.train().getId().equals(train.getId()));
                trainInstances.add(updatedInstance);
                trainInstances.sort(Comparator.comparing(trainInstance -> trainInstance.train().getName()));

                if (deviceManager.isConnected()) {
                    try {
                        reregisterConsumer(updatedInstance, deviceManager);
                    } catch (DeviceAccessException e) {
                        log.error("can't register consumer for train {}", updatedInstance.train(), e);
                    }
                }
            }, () -> trainInstances.removeIf(y -> y.train().getId() == event.trainId()));
    }

    private void reregisterConsumer(final TrainInstance trainInstance, DeviceManager deviceManager) throws DeviceAccessException {
        if (trainInstance.train().getAddressByte() >= 0 && deviceManager.isConnected()) {
            TrainModule trainModule = getTrainModule(trainInstance.train(), deviceManager);
            trainModule.removeAllTrainDataListeners();
            trainModule.addTrainDataListener(new TrainDataListener() {
                @Override
                public void drivingLevelChanged(int i) {
                    drivingLevelControl.levelReported(trainInstance.train().getId(), i);
                    trainInstance.trainStatus().setDrivingLevel(i);
                    eventBroadcaster.fireEvent(new TrainDrivingLevelEvent(trainInstance.train().getId(), i));
                }

                @Override
                public void drivingDirectionChanged(TrainModule.DRIVING_DIRECTION driving_direction) {
                    trainInstance.trainStatus().setDirection(switch (driving_direction) {
                        case FORWARD -> Train.DRIVING_DIRECTION.FORWARD;
                        case BACKWARD -> Train.DRIVING_DIRECTION.BACKWARD;
                    });
                    eventBroadcaster.fireEvent(new TrainDrivingDirectionEvent(trainInstance.train().getId(),
                        TrainDrivingDirectionEvent.DRIVING_DIRECTION.valueOf(driving_direction.name())));
                }

                @Override
                public void functionStateChanged(int functionAddress, int functionBit, boolean active) {
                    for (TrainFunction trainFunction : trainInstance.train().getFunctions()) {
                        if (trainFunction.getConfiguration().getAddress() != null
                            && trainFunction.getConfiguration().getBit() != null) {
                            if (trainFunction.getConfiguration().getAddress() == functionAddress
                                && trainFunction.getConfiguration().getBit() == functionBit) {
                                eventBroadcaster
                                    .fireEvent(new TrainFunctionStateEvent(trainInstance.train().getId(),
                                        trainFunction, active));
                            }
                        }
                    }
                }

                @Override
                public void lightStateChanged(boolean state) {
                    // TODO migrate to train function
                    eventBroadcaster.fireEvent(new TrainLightStateEvent(trainInstance.train().getId(), state));
                }

                @Override
                public void hornStateChanged(boolean state) {
                    // TODO migrate to train function
                    eventBroadcaster.fireEvent(new TrainHornStateEvent(trainInstance.train().getId(), state));
                }
            });
        }
    }

    /**
     * Change the driving level of a driving train by an automatic control, e.g. a track block. The level is given in
     * percent of the level the train was last set to by manual control or by its start, so several changes don't add up.
     * A standing train is not started, also not if the bus has not confirmed its stop yet.
     */
    public void updateAutomaticDrivingLevel(Train train, int percent) {
        trainInstances.stream().filter(trainInstance -> trainInstance.train().getId().equals(train.getId())).findFirst()
                .ifPresent(trainInstance -> drivingLevelControl.changeLevelOfDrivingTrain(trainInstance.train(), percent));
    }

    public void updateDrivingLevel(long id, int level) {
        updateDrivingLevel(getTrain(id), level);
    }

    /**
     * Change the driving level of the train at once, as used for manual control. A running ramp is ended.
     */
    public void updateDrivingLevel(Train train, int level) {
        drivingLevelControl.changeLevel(train, level);
    }

    /**
     * Change the driving level of the train for an automatic control. The level is reached step by step (see
     * {@link DrivingLevelRamp}), except for level 0, which stops the train immediately.
     */
    public void updateDrivingLevelWithRamp(Train train, int level) {
        drivingLevelControl.changeLevelWithRamp(train, level);
    }

    public void toggleDrivingDirection(long id, boolean forward) {
        int address = getTrain(id).getAddress();
        try {
            deviceManager.getConnectedDevice().orElseThrow(() -> new RuntimeException("no connected device"))
                .getTrainModule((byte) address)
                .setDirection(forward ? TrainModule.DRIVING_DIRECTION.FORWARD : TrainModule.DRIVING_DIRECTION.BACKWARD);
        } catch (DeviceAccessException e) {
            String msg = "can't change level of train " + id;
            log.error(msg, e);
            throw new RuntimeException(msg);
        }
    }

    public void toggleHorn(long id, boolean on) {
        getTrainModule(id).setHorn(on);
    }

    public void toggleLight(long id, boolean on) {
        getTrainModule(id).setLight(on);
    }

    public void toggleFunctionState(long trainId, long functionId, boolean state) {
        final var trainFunction = getTrain(trainId).getFunctions().stream()
            .filter(f -> f.getId().equals(functionId))
            .findFirst()
            .orElseThrow(() -> new NotFoundException("function not found"));

        validateConfiguration(trainFunction);

        try {
            final var trainModule = getTrainModule(trainId);
            final var functionConfiguration = trainFunction.getConfiguration();
            trainModule.setFunctionState(
                deviceManager.getConnectedDevice().orElseThrow(() -> new RuntimeException("no connected device"))
                    .getBusAddress(functionConfiguration.getBus(), functionConfiguration.getAddress()),
                functionConfiguration.getBit(), state);
        } catch (DeviceAccessException e) {
            String msg = String.format("can't change state of function %s of train %d", trainFunction.getAlias(), trainId);
            log.error(msg, e);
            throw new RuntimeException(msg);
        }
    }

    private static void validateConfiguration(TrainFunction trainFunction) {
        if (trainFunction.getConfiguration() == null) {
            throw new IllegalArgumentException("configuration not set");
        }
        if (trainFunction.getConfiguration().getBus() == null) {
            throw new IllegalArgumentException("bus not set");
        }
        if (trainFunction.getConfiguration().getAddress() == null) {
            throw new IllegalArgumentException("address not set");
        }
        if (trainFunction.getConfiguration().getBit() == null) {
            throw new IllegalArgumentException("bit not set");
        }
    }

    private Train getTrain(long id) {
        return trainManager.getById(id)
            .orElseThrow(() -> new NotFoundException("no train for id %d exists".formatted(id)));
    }

    private TrainModule getTrainModule(long id, int... additionalAddresses) {
        int address = getTrain(id).getAddress();
        try {
            return deviceManager.getConnectedDevice().orElseThrow(() -> new RuntimeException("no connected device"))
                .getTrainModule(address, additionalAddresses);
        } catch (DeviceAccessException e) {
            throw new RuntimeException("can't found train for address");
        }
    }

    private TrainModule getTrainModule(Train train, DeviceManager deviceManager) throws DeviceAccessException {
        Set<Integer> additionalAddresses = new HashSet<>();
        for (TrainFunction trainFunction : train.getFunctions()) {
            if (trainFunction != null && trainFunction.getConfiguration() != null) {
                additionalAddresses.add(trainFunction.getConfiguration().getAddress());
            }
        }
        return deviceManager.getConnectedDevice().orElseThrow(() -> new RuntimeException("no connected device"))
            .getTrainModule(train.getAddressByte(),
            additionalAddresses.stream().mapToInt(Integer::intValue).toArray());
    }

}
