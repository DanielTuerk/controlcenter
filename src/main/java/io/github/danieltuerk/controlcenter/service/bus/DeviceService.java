package io.github.danieltuerk.controlcenter.service.bus;

import io.github.danieltuerk.controlcenter.EventBroadcaster;
import io.github.danieltuerk.controlcenter.MetricConstants;
import io.github.danieltuerk.controlcenter.shared.bus.ProgrammerModeEvent;
import io.github.danieltuerk.controlcenter.shared.bus.RailVoltageEvent;
import io.github.danieltuerk.controlcenter.shared.bus.SystemFormatEvent;
import io.github.danieltuerk.controlcenter.shared.device.DeviceConnectionEvent;
import io.github.danieltuerk.controlcenter.shared.device.DeviceDataChangedEvent;
import io.github.danieltuerk.controlcenter.shared.device.DeviceInfo;
import io.github.danieltuerk.selectrix4java.device.Device;
import io.github.danieltuerk.selectrix4java.device.DeviceAccessException;
import io.github.danieltuerk.selectrix4java.device.DeviceConnectionListener;
import io.github.danieltuerk.selectrix4java.device.DeviceManager;
import io.github.danieltuerk.selectrix4java.device.DeviceManager.DEVICE_TYPE;
import io.github.danieltuerk.selectrix4java.device.Programmer;
import io.github.danieltuerk.selectrix4java.device.RailVoltageListener;
import io.github.danieltuerk.selectrix4java.device.SystemFormatListener;
import io.github.danieltuerk.selectrix4java.device.serial.SerialDevice;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.Startup;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.Optional;

/**
 * @author Daniel Tuerk
 */
@Slf4j
@Startup
@ApplicationScoped
public class DeviceService {

    private static final Duration RAIL_VOLTAGE_CHECK_INTERVAL = Duration.ofMillis(500);
    private static final Duration RAIL_VOLTAGE_OFF_TIMEOUT = Duration.ofSeconds(3);

    private final DeviceManager selectrixDeviceManager;
    private final io.github.danieltuerk.controlcenter.service.bus.DeviceManager deviceManager;
    private final EventBroadcaster eventBroadcaster;
    private final Event<DeviceConnectionEvent> deviceConnectionEvent;
    private final RailVoltageListener railVoltageListener;
    private final SystemFormatListener systemFormatListener;
    private final Programmer.ModeListener programmerModeListener;
    private final BusService busService;
    private final MeterRegistry meterRegistry;
    private Device activeDevice;
    private DeviceInfo activeDeviceInfo;

    @Inject
    public DeviceService(DeviceManager selectrixDeviceManager,
                         final EventBroadcaster eventBroadcaster,
                         io.github.danieltuerk.controlcenter.service.bus.DeviceManager deviceManager, BusService busService,
                         MeterRegistry meterRegistry, Event<DeviceConnectionEvent> deviceConnectionEvent) {
        this.deviceConnectionEvent = deviceConnectionEvent;
        this.deviceManager = deviceManager;
        this.selectrixDeviceManager = selectrixDeviceManager;
        this.eventBroadcaster = eventBroadcaster;
        this.busService = busService;
        this.meterRegistry = meterRegistry;

        initConnectionListener();

        railVoltageListener = isOn -> eventBroadcaster.fireEvent(new RailVoltageEvent(isOn));
        systemFormatListener = systemFormat -> eventBroadcaster.fireEvent(new SystemFormatEvent(systemFormat));
        programmerModeListener = new Programmer.ModeListener() {
            @Override
            public void programmerModeEnabled() {
                fireEvent(true);
            }

            @Override
            public void programmerModeDisabled() {
                fireEvent(false);
            }

            private void fireEvent(boolean enabled) {
                eventBroadcaster.fireEvent(new ProgrammerModeEvent(enabled));
            }
        };

        meterRegistry.gauge(MetricConstants.DEVICE_CONNECTED, this,
                deviceService -> deviceService.getConnectedDevice().isPresent() ? 1 : 0);
    }

    public void onDeviceDataChanged(@Observes DeviceDataChangedEvent evt) {
        log.info("DeviceDataChangedEvent: {}", evt);

        initConnectionListener();
    }

    /**
     * Select the device for the next connect. Rejected while another device is connected: it has to be disconnected
     * explicitly, so that no client can stop a running layout by accident.
     */
    public void changeDevice(DeviceInfo deviceInfo) throws DeviceAccessException {
        Device device = selectrixDeviceManager.getDeviceById(deviceInfo.getKey())
            .orElseThrow(() -> new DeviceAccessException("no device registered for key: %s available: %s"
                .formatted(deviceInfo.getKey(), selectrixDeviceManager.getDevices())));
        if (device != activeDevice && getConnectedDevice().isPresent()) {
            throw new DeviceAccessException("disconnect the connected device first: %s"
                    .formatted(activeDeviceInfo.getKey()));
        }
        activeDevice = device;
        activeDeviceInfo = deviceInfo;
    }

    /**
     * Release the port on shutdown, which includes the live reload of the dev mode where the JVM keeps running.
     */
    void onShutdown(@Observes ShutdownEvent evt) throws DeviceAccessException {
        if (getConnectedDevice().isPresent()) {
            disconnect();
        }
    }

    public void connect() throws DeviceAccessException {
        if (activeDevice == null) throw new DeviceAccessException("no active device");
        if (activeDevice.isConnected()) throw new DeviceAccessException("device already connected");

        activeDevice.connect();
        meterRegistry.counter(MetricConstants.DEVICE_CONNECT_TOTAL).increment();
    }

    public void disconnect() throws DeviceAccessException {
        if (activeDevice == null) throw new DeviceAccessException("no active device");
        if (!activeDevice.isConnected()) throw new DeviceAccessException("device not connected");
        switchOffRailVoltage(activeDevice);
        activeDevice.disconnect();
        meterRegistry.counter(MetricConstants.DEVICE_DISCONNECT_TOTAL).increment();
    }

    /**
     * Stop the trains, they would otherwise keep driving without any control. The command is only queued and the
     * disconnect drops the queue, so wait until the central unit reports the voltage as off. A failure is logged only:
     * a broken connection still has to be closable.
     */
    private void switchOffRailVoltage(Device device) {
        try {
            // the programmer mode pauses the bus, nothing would be sent
            device.programmer().leaveMode();
            device.setRailVoltage(false);
            final long deadline = System.nanoTime() + RAIL_VOLTAGE_OFF_TIMEOUT.toNanos();
            // wait at least once: the reported state can be older than the queued command
            do {
                Thread.sleep(RAIL_VOLTAGE_CHECK_INTERVAL);
            } while (device.getRailVoltage() && System.nanoTime() < deadline);
            if (device.getRailVoltage()) {
                log.error("rail voltage is still on, disconnecting anyway");
            }
        } catch (DeviceAccessException | RuntimeException e) {
            log.error("can't switch off the rail voltage, disconnecting anyway", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("interrupted while switching off the rail voltage", e);
        }
    }

    public Optional<Device> getConnectedDevice() {
        return activeDevice != null && activeDevice.isConnected() ? Optional.of(activeDevice) : Optional.empty();
    }

    private void initConnectionListener() {
        log.debug("init connection listeners");
        reregisterDevices();

        selectrixDeviceManager.addDeviceConnectionListener(new DeviceConnectionListener() {
            @Override
            public void connected(Device device) {
                if (device.equals(activeDevice)) {
                    // fire initial rail voltage state
                    fireConnectionEvent(true);
                    // add listener to receive state change
                    device.addRailVoltageListener(railVoltageListener);
                    device.addSystemFormatListener(systemFormatListener);
                    device.programmer().addModeListener(programmerModeListener);
                    // throw initial value, because it could be zero
                    eventBroadcaster.fireEvent(new SystemFormatEvent(busService.getSystemFormat()));
                }
            }

            @Override
            public void disconnected(Device device) {
                if (device.equals(activeDevice)) {
                    fireConnectionEvent(false);
                    device.programmer().removeModeListener(programmerModeListener);
                    // a lost connection doesn't report the end of the programmer mode
                    eventBroadcaster.fireEvent(new ProgrammerModeEvent(false));
                    device.removeRailVoltageListener(railVoltageListener);
                    device.removeSystemFormatListener(systemFormatListener);
                }
            }
        });
    }

    private void fireConnectionEvent(boolean connected) {
        final var event = new DeviceConnectionEvent(activeDeviceInfo, connected);
        deviceConnectionEvent.fire(event);
        eventBroadcaster.fireEvent(event);
    }

    private void reregisterDevices() {
        selectrixDeviceManager.getDevices().forEach(selectrixDeviceManager::removeDevice);
        deviceManager.load().forEach(deviceInfo -> {
            Device device = selectrixDeviceManager.createDevice(
                DEVICE_TYPE.valueOf(deviceInfo.getType().name()),
                deviceInfo.getKey(),
                SerialDevice.DEFAULT_BAUD_RATE_FCC);
            selectrixDeviceManager.registerDevice(device);
        });
    }

}
