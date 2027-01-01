package io.github.danieltuerk.controlcenter.service.track;

import io.github.danieltuerk.controlcenter.shared.bus.BusAddressBit;
import io.github.danieltuerk.controlcenter.shared.track.model.AbstractTrackPart;
import io.github.danieltuerk.controlcenter.shared.track.model.BusDataConfiguration;
import io.github.danieltuerk.controlcenter.shared.track.model.HasToggleFunction;
import io.github.danieltuerk.controlcenter.shared.track.model.Signal;
import io.github.danieltuerk.selectrix4java.bus.BusAddress;
import io.github.danieltuerk.selectrix4java.device.Device;
import io.github.danieltuerk.selectrix4java.device.DeviceAccessException;
import io.github.danieltuerk.selectrix4java.device.DeviceManager;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

/**
 * @author Daniel Tuerk
 */
@Slf4j
@ApplicationScoped
public class TrackViewerService {

    private final DeviceManager deviceManager;

    private final SignalStateService signalStateService;

    @Inject
    public TrackViewerService(DeviceManager deviceManager, SignalStateService signalStateService) {
        this.deviceManager = deviceManager;
        this.signalStateService = signalStateService;
    }

    public void toggleTrackPart(AbstractTrackPart trackPart) throws DeviceAccessException {
        if (trackPart instanceof HasToggleFunction) {
            var trackPartConfig = ((HasToggleFunction) trackPart).getToggleFunction();
            if (trackPartConfig != null && trackPartConfig.isValid()) {
                final var busAddress = deviceManager.getConnectedDevice()
                    .orElseThrow(() -> new DeviceAccessException("no connected device"))
                    .getBusAddress(trackPartConfig.getBus(), trackPartConfig.getAddress().byteValue());
                if (busAddress.getBitState(trackPartConfig.getBit())) {
                    busAddress.clearBit(trackPartConfig.getBit());
                    } else {
                    busAddress.setBit(trackPartConfig.getBit());
                    }
                    busAddress.send();
                }
            }
    }

    public void toggleTrackParts(Map<BusDataConfiguration, Boolean> trackPartStates) {
        Set<BusAddressBit> busAddressBits = new HashSet<>();
        for (final Entry<BusDataConfiguration, Boolean> entry : trackPartStates.entrySet()) {
            final var busDataConfiguration = entry.getKey();
            if (busDataConfiguration != null && busDataConfiguration.isValid()) {
                busAddressBits.add(new BusAddressBit(busDataConfiguration.getBus(), busDataConfiguration.getAddress(),
                    busDataConfiguration.getBit(), entry.getValue()));
            }
        }
        sendTrackPartStates(busAddressBits);
    }

    private synchronized void sendTrackPartStates(Set<BusAddressBit> busAddressBits) {
        try {
            Device connectedDevice = deviceManager.getConnectedDevice()
                .orElseThrow(() -> new DeviceAccessException("no connected device"));

            // collect addresses to change to avoid multiple send calls for single address
            List<BusAddress> busAddressesToUpdateData = new ArrayList<>();
            for (BusAddressBit config : busAddressBits) {
                if (config != null) {
                    BusAddress busAddress = connectedDevice.getBusAddress(config.bus(), (byte) config.address());

                    if (!busAddressesToUpdateData.contains(busAddress)) {
                        busAddressesToUpdateData.add(busAddress);
                    }

                    if (config.bitState()) {
                        busAddress.setBit(config.bit());
                    } else {
                        busAddress.clearBit(config.bit());
                    }
                }
            }

            // send data of each address
            for (BusAddress busAddress : busAddressesToUpdateData) {
                busAddress.send();
            }

        } catch (DeviceAccessException e) {
            String msg = "can't change data of addresses";
            log.error(msg, e);
            throw new RuntimeException(msg);
        }
    }

    /**
     * Check the current bus data for the red light of the signal.
     *
     * @param signal {@link Signal}
     * @return {@code true} if red is on, {@code false} if it is off, not configured or unknown
     */
    public boolean isSignalRed(Signal signal) {
        final var red = signal.getSignalLightsConfigurations(signal.getType()).get(Signal.LIGHT.RED1);
        if (red == null || !red.isValid()) {
            return false;
        }
        try {
            return deviceManager.getConnectedDevice()
                    .orElseThrow(() -> new DeviceAccessException("no connected device"))
                    .getBusAddress(red.getBus(), red.getAddress().byteValue())
                    .getBitState(red.getBit()) == red.getBitState();
        } catch (DeviceAccessException e) {
            log.error("can't read state of signal {}", signal, e);
            return false;
        }
    }

    public void switchSignal(Signal signal, Signal.FUNCTION signalFunction) {
        log.debug("switch signal {} to {}", signal, signalFunction);
        sendTrackPartStates(signalStateService.convertToLights(signal, signalFunction));
    }

}
