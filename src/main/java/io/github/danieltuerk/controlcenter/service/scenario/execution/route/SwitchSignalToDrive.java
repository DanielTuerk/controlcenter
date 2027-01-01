package io.github.danieltuerk.controlcenter.service.scenario.execution.route;

import io.github.danieltuerk.controlcenter.service.config.ConfigService;
import io.github.danieltuerk.controlcenter.service.track.TrackViewerService;
import io.github.danieltuerk.controlcenter.shared.track.model.Signal;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.infrastructure.Infrastructure;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;

@Slf4j
@ApplicationScoped
class SwitchSignalToDrive {

    private final TrackViewerService trackViewerService;
    private final ConfigService configService;

    @Inject
    SwitchSignalToDrive(TrackViewerService trackViewerService, ConfigService configService) {
        this.trackViewerService = trackViewerService;
        this.configService = configService;
    }

    void call(final Signal signal, Signal.FUNCTION signalFunction, boolean switchBackToHp0) {
        log.info("switch signal to {} {}", signalFunction, signal);
        trackViewerService.switchSignal(signal, signalFunction);

        if (switchBackToHp0) {
            // switch back to HP0 after a delay, without blocking the caller
            Uni.createFrom().voidItem().onItem()
                    .delayIt().by(Duration.ofSeconds(configService.getHp0AfterTrainPassDelayInSeconds()))
                    .emitOn(Infrastructure.getDefaultWorkerPool())
                    .invoke(() -> trackViewerService.switchSignal(signal, Signal.FUNCTION.HP0))
                    .subscribe().with(
                            unused -> log.debug("signal {} switched back to HP0", signal),
                            failure -> log.error("failed to switch signal {} back to HP0", signal, failure)
                    );
        }
    }
}
