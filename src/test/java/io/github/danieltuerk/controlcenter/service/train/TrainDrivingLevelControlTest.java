package io.github.danieltuerk.controlcenter.service.train;

import io.github.danieltuerk.controlcenter.service.config.ConfigService;
import io.github.danieltuerk.controlcenter.shared.train.Train;
import io.github.danieltuerk.selectrix4java.device.Device;
import io.github.danieltuerk.selectrix4java.device.DeviceManager;
import io.github.danieltuerk.selectrix4java.train.TrainModule;
import io.quarkus.runtime.BlockingOperationControl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Order of sent levels and the reports of the bus, which the test device can't control.
 */
class TrainDrivingLevelControlTest {

    private final TrainModule trainModule = mock(TrainModule.class);
    private final ConfigService configService = mock(ConfigService.class);
    private final Train train = new Train();
    /**
     * Not initialized outside of Quarkus.
     */
    private final MockedStatic<BlockingOperationControl> blockingControl = mockStatic(BlockingOperationControl.class);
    private TrainDrivingLevelControl control;

    @BeforeEach
    void setUp() throws Exception {
        blockingControl.when(BlockingOperationControl::isBlockingAllowed).thenReturn(true);
        train.setId(1L);
        train.setAddress(5);

        final var device = mock(Device.class);
        when(device.getTrainModule(anyInt(), any(int[].class))).thenReturn(trainModule);
        final var deviceManager = mock(DeviceManager.class);
        when(deviceManager.getConnectedDevice()).thenReturn(Optional.of(device));
        when(configService.isDrivingLevelRampEnabled()).thenReturn(true);
        when(configService.getDrivingLevelRampStep()).thenReturn(2);
        when(configService.getDrivingLevelRampIntervalInMillis()).thenReturn(200L);

        control = new TrainDrivingLevelControl(deviceManager, configService);
    }

    @AfterEach
    void tearDown() {
        blockingControl.close();
        control.shutdown();
    }

    @Test
    void lateConfirmationOfTheStopKeepsTheNewRamp() {
        control.levelReported(1L, 10);
        control.changeLevel(train, 0);
        control.changeLevelWithRamp(train, 6);
        control.levelReported(1L, 0);

        verify(trainModule, timeout(2000)).setDrivingLevel(6);
    }

    @Test
    void externalStopEndsTheRamp() {
        control.changeLevelWithRamp(train, 6);
        control.levelReported(1L, 2);
        control.levelReported(1L, 0);

        verify(trainModule, after(500).never()).setDrivingLevel(4);
    }

    /**
     * The stop of a standing train is never confirmed, this must not hide a later external stop.
     */
    @Test
    void externalStopEndsTheRampAfterAnUnconfirmedStop() {
        control.changeLevel(train, 0);
        control.changeLevelWithRamp(train, 6);
        control.levelReported(1L, 2);
        control.levelReported(1L, 0);

        verify(trainModule, after(500).never()).setDrivingLevel(4);
    }

    @Test
    void blockDoesNotStartATrainWithAnUnconfirmedStop() {
        control.levelReported(1L, 10);
        control.changeLevel(train, 0);
        control.changeLevelOfDrivingTrain(train, 60);

        verify(trainModule, never()).setDrivingLevel(6);
        verify(trainModule, never()).setDrivingLevel(2);
    }

    @Test
    void blockStillBrakesWithInvalidRampConfig() {
        when(configService.getDrivingLevelRampStep()).thenThrow(new NumberFormatException("empty"));
        control.levelReported(1L, 14);

        control.changeLevelOfDrivingTrain(train, 50);

        verify(trainModule).setDrivingLevel(7);
    }

    @Test
    void blockChangesDoNotAddUp() {
        withoutRamp();
        control.changeLevel(train, 10);

        control.changeLevelOfDrivingTrain(train, 50);
        control.levelReported(1L, 5);
        control.changeLevelOfDrivingTrain(train, 150);

        verify(trainModule).setDrivingLevel(15);
    }

    @Test
    void lateReportOfAnOwnLevelKeepsTheBaseLevel() {
        withoutRamp();
        control.changeLevel(train, 8);
        control.changeLevel(train, 10);
        control.levelReported(1L, 8);

        control.changeLevelOfDrivingTrain(train, 50);

        verify(trainModule).setDrivingLevel(5);
    }

    @Test
    void externalLevelIsTheNewBaseLevel() {
        withoutRamp();
        control.changeLevel(train, 10);
        control.levelReported(1L, 10);
        control.levelReported(1L, 20);

        control.changeLevelOfDrivingTrain(train, 50);

        // once by the manual change, once as 50 % of the external level
        verify(trainModule, times(2)).setDrivingLevel(10);
    }

    /**
     * The bus doesn't report a level which is already set, so a later report of it is an external change.
     */
    @Test
    void externalLevelIsDetectedAfterABlockWithoutChange() {
        withoutRamp();
        control.changeLevel(train, 10);
        control.levelReported(1L, 10);
        control.changeLevelOfDrivingTrain(train, 100);
        control.levelReported(1L, 9);
        control.levelReported(1L, 20);
        control.levelReported(1L, 10);

        control.changeLevelOfDrivingTrain(train, 50);

        verify(trainModule).setDrivingLevel(5);
    }

    /**
     * The external change reached the bus before the own level, whose report follows.
     */
    @Test
    void ownLevelReportedAfterAnExternalOneIsNotTheBaseLevel() {
        withoutRamp();
        control.changeLevel(train, 10);
        control.levelReported(1L, 10);
        control.changeLevelOfDrivingTrain(train, 50);
        control.levelReported(1L, 20);
        control.levelReported(1L, 5);

        control.changeLevelOfDrivingTrain(train, 150);

        verify(trainModule).setDrivingLevel(30);
    }

    @Test
    void externalLevelIsDetectedAfterAConfirmedStop() {
        withoutRamp();
        control.changeLevel(train, 10);
        control.changeLevel(train, 0);
        // the bus only reports the latest level
        control.levelReported(1L, 0);
        control.changeLevel(train, 20);
        control.levelReported(1L, 20);
        control.changeLevelOfDrivingTrain(train, 50);
        control.levelReported(1L, 10);
        control.levelReported(1L, 12);
        control.levelReported(1L, 10);

        control.changeLevelOfDrivingTrain(train, 50);

        verify(trainModule).setDrivingLevel(5);
    }

    @Test
    void blockLevelStaysWithinTheLevelsOfADrivingTrain() {
        withoutRamp();
        control.changeLevel(train, 2);
        control.changeLevelOfDrivingTrain(train, 20);
        verify(trainModule).setDrivingLevel(1);

        control.changeLevel(train, 25);
        control.changeLevelOfDrivingTrain(train, 200);
        verify(trainModule).setDrivingLevel(31);
    }

    private void withoutRamp() {
        when(configService.isDrivingLevelRampEnabled()).thenReturn(false);
    }
}
