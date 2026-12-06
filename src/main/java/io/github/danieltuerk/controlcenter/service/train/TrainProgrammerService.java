package io.github.danieltuerk.controlcenter.service.train;

import io.github.danieltuerk.controlcenter.api.train.programmer.FirmwareVersionDto;
import io.github.danieltuerk.controlcenter.api.train.programmer.ProgrammerFormat;
import io.github.danieltuerk.controlcenter.api.train.programmer.Sx1AuxChannel;
import io.github.danieltuerk.controlcenter.api.train.programmer.Sx1ExtendedTrainDto;
import io.github.danieltuerk.controlcenter.api.train.programmer.Sx1TrainDto;
import io.github.danieltuerk.controlcenter.api.train.programmer.TrainProgrammerDto;
import io.github.danieltuerk.controlcenter.service.bus.DeviceService;
import io.github.danieltuerk.selectrix4java.device.DeviceAccessException;
import io.github.danieltuerk.selectrix4java.device.Programmer;
import io.github.danieltuerk.selectrix4java.device.Sx1Decoder;
import io.github.danieltuerk.selectrix4java.device.Sx1ExtendedDecoder;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.time.Duration;
import java.time.Instant;

/**
 * Programming of a train's decoder. SX1 settings are read and written as a whole, depending on the
 * {@link ProgrammerFormat}. SX2 decoders are accessed parameter by parameter.
 * <p>
 * Reading and writing the SX1 extended settings overwrites the SX1 base settings of the decoder, they have to be
 * written again afterwards. This is a behavior of the Doehler &amp; Haass decoder (see its manual), not of the FCC or
 * of this application.
 * <p>
 * Only decoders of Doehler &amp; Haass are supported.
 * <p>
 * The first command enables the programmer mode, which pauses the bus. The mode is left by {@link #leave()} or after
 * the idle timeout, e.g. if the browser was closed.
 */
@Slf4j
@ApplicationScoped
public class TrainProgrammerService {

    /**
     * Identification of a Doehler &amp; Haass decoder, which can't be written. Writing parameter 101 resets the decoder.
     */
    private static final int FIRST_READ_ONLY_PARAMETER = 101;
    private static final int LAST_READ_ONLY_PARAMETER = 106;

    private final DeviceService deviceService;
    private final Duration idleTimeout;
    private volatile Instant lastCommand = Instant.MIN;

    public TrainProgrammerService(DeviceService deviceService,
            @ConfigProperty(name = "controlcenter.programmer.idle-timeout", defaultValue = "5m") Duration idleTimeout) {
        this.deviceService = deviceService;
        this.idleTimeout = idleTimeout;
    }

    public TrainProgrammerDto load(ProgrammerFormat format) throws DeviceAccessException {
        return execute(programmer -> switch (format) {
            case SX1 -> toDto(programmer.sx1().read());
            case SX1_EXTENDED -> toDto(programmer.sx1().readExtended());
        });
    }

    public void write(ProgrammerFormat format, TrainProgrammerDto dto) throws DeviceAccessException {
        if (dto == null || dto.type() != format) {
            throw new IllegalArgumentException("data doesn't match the format " + format);
        }
        execute(programmer -> {
            switch (dto) {
                case Sx1TrainDto sx1 -> programmer.sx1().write(toDecoder(sx1));
                case Sx1ExtendedTrainDto extended -> programmer.sx1().writeExtended(toDecoder(extended));
                default -> throw new UnsupportedOperationException(format + " support not yet implemented");
            }
            return null;
        });
    }

    public int readSx2(int parameter) throws DeviceAccessException {
        return execute(programmer -> programmer.sx2().read(parameter));
    }

    public void writeSx2(int parameter, int value) throws DeviceAccessException {
        if (parameter >= FIRST_READ_ONLY_PARAMETER && parameter <= LAST_READ_ONLY_PARAMETER) {
            throw new IllegalArgumentException("parameter %d is read only".formatted(parameter));
        }
        execute(programmer -> {
            programmer.sx2().write(parameter, value);
            return null;
        });
    }

    /**
     * Ask the central unit for its firmware version. This doesn't enable the programmer mode.
     *
     * @return firmware version
     * @throws DeviceAccessException if the central unit doesn't reply
     */
    public FirmwareVersionDto readFirmwareVersion() throws DeviceAccessException {
        var version = deviceService.getConnectedDevice()
                .orElseThrow(() -> new IllegalStateException("Device not connected"))
                .programmer().readFirmwareVersion();
        return new FirmwareVersionDto(version.major(), version.minor(), version.toString());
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

    @FunctionalInterface
    private interface ProgrammerCommand<T> {
        T run(Programmer programmer) throws DeviceAccessException;
    }

    /**
     * Run the command and restart the idle timeout.
     */
    private <T> T execute(ProgrammerCommand<T> command) throws DeviceAccessException {
        var programmer = deviceService.getConnectedDevice()
                .orElseThrow(() -> new IllegalStateException("Device not connected"))
                .programmer();
        lastCommand = Instant.now();
        try {
            return command.run(programmer);
        } finally {
            lastCommand = Instant.now();
        }
    }

    private Sx1TrainDto toDto(Sx1Decoder decoder) {
        return new Sx1TrainDto(decoder.address(), decoder.twoPartStop(), decoder.vmax(), decoder.afb(),
                decoder.pulseWidth());
    }

    private Sx1Decoder toDecoder(Sx1TrainDto dto) {
        return new Sx1Decoder(dto.address(), dto.twoPartStop(), dto.vmax(), dto.afb(), dto.pulseWidth());
    }

    private Sx1ExtendedTrainDto toDto(Sx1ExtendedDecoder decoder) {
        return new Sx1ExtendedTrainDto(decoder.swapRail(), decoder.swapMotor(), decoder.swapLight(), decoder.afb(),
                Sx1AuxChannel.valueOf(decoder.auxChannel().name()), decoder.controlVariant());
    }

    private Sx1ExtendedDecoder toDecoder(Sx1ExtendedTrainDto dto) {
        if (dto.auxChannel() == null) {
            throw new IllegalArgumentException("auxChannel is missing");
        }
        return new Sx1ExtendedDecoder(dto.swapEngineConnection(), dto.swapLightConnection(),
                dto.swapRailConnection(), dto.afb(), Sx1ExtendedDecoder.AuxChannel.valueOf(dto.auxChannel().name()),
                dto.ruleVariant());
    }
}
