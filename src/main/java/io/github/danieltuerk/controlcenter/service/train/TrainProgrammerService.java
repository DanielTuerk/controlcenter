package io.github.danieltuerk.controlcenter.service.train;

import io.github.danieltuerk.controlcenter.api.train.programmer.ProgrammerFormat;
import io.github.danieltuerk.controlcenter.api.train.programmer.Sx1TrainDto;
import io.github.danieltuerk.controlcenter.api.train.programmer.TrainProgrammerDto;
import io.github.danieltuerk.controlcenter.service.bus.DeviceService;
import io.github.danieltuerk.selectrix4java.device.DeviceAccessException;
import io.github.danieltuerk.selectrix4java.device.Programmer;
import io.github.danieltuerk.selectrix4java.device.Sx1Decoder;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.time.Duration;
import java.time.Instant;

/**
 * Programming of a train's decoder. Reading and writing depend on the {@link ProgrammerFormat} of the decoder, e.g. SX1.
 * <p>
 * The first command enables the programmer mode, which pauses the bus. The mode is left by {@link #leave()} or after
 * the idle timeout, e.g. if the browser was closed.
 */
@Slf4j
@ApplicationScoped
public class TrainProgrammerService {

    private final DeviceService deviceService;
    private final Duration idleTimeout;
    private volatile Instant lastCommand = Instant.MIN;

    public TrainProgrammerService(DeviceService deviceService,
            @ConfigProperty(name = "controlcenter.programmer.idle-timeout", defaultValue = "5m") Duration idleTimeout) {
        this.deviceService = deviceService;
        this.idleTimeout = idleTimeout;
    }

    public TrainProgrammerDto load(ProgrammerFormat format) throws DeviceAccessException {
        var programmer = programmer();
        lastCommand = Instant.now();
        try {
            return switch (format) {
                case SX1 -> toDto(programmer.sx1().read());
                case SX1_EXTENDED -> throw new UnsupportedOperationException("SX1 Extended support not yet implemented");
                case SX2 -> throw new UnsupportedOperationException("SX2 support not yet implemented");
            };
        } finally {
            lastCommand = Instant.now();
        }
    }

    public void write(ProgrammerFormat format, TrainProgrammerDto dto) throws DeviceAccessException {
        if (dto == null || dto.type() != format) {
            throw new IllegalArgumentException("data doesn't match the format " + format);
        }
        var programmer = programmer();
        lastCommand = Instant.now();
        try {
            switch (dto) {
                case Sx1TrainDto sx1 -> programmer.sx1().write(toDecoder(sx1));
                default -> throw new UnsupportedOperationException(format + " support not yet implemented");
            }
        } finally {
            lastCommand = Instant.now();
        }
    }

    /**
     * Leave the programmer mode and resume the bus. Does nothing if the mode is off or no device is connected.
     *
     * @throws DeviceAccessException if the mode can't be left, it stays enabled
     */
    public void leave() throws DeviceAccessException {
        var device = deviceService.getConnectedDevice();
        if (device.isPresent()) {
            device.get().programmer().leaveMode();
        }
    }

    @Scheduled(every = "30s", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void leaveIfIdle() {
        leaveIfIdle(Instant.now());
    }

    void leaveIfIdle(Instant now) {
        var idle = deviceService.getConnectedDevice()
                .map(device -> device.programmer().isModeEnabled())
                .orElse(false)
                && !now.isBefore(lastCommand.plus(idleTimeout));
        if (idle) {
            log.info("leave the programmer mode after {} without a command", idleTimeout);
            try {
                leave();
            } catch (DeviceAccessException e) {
                log.error("can't leave the idle programmer mode, retry later", e);
            }
        }
    }

    private Programmer programmer() {
        return deviceService.getConnectedDevice()
                .orElseThrow(() -> new IllegalStateException("Device not connected"))
                .programmer();
    }

    private Sx1TrainDto toDto(Sx1Decoder decoder) {
        return new Sx1TrainDto(decoder.address(), decoder.twoPartStop(), decoder.vmax(), decoder.afb(),
                decoder.pulseWidth());
    }

    private Sx1Decoder toDecoder(Sx1TrainDto dto) {
        return new Sx1Decoder(dto.address(), dto.twoPartStop(), dto.vmax(), dto.afb(), dto.pulseWidth());
    }
}
