package io.github.danieltuerk.controlcenter.service.track.block;

import io.github.danieltuerk.controlcenter.EventBroadcaster;
import io.github.danieltuerk.controlcenter.service.constrution.ConstructionService;
import io.github.danieltuerk.controlcenter.service.track.TrackProvider;
import io.github.danieltuerk.controlcenter.service.train.TrainManager;
import io.github.danieltuerk.controlcenter.service.train.TrainService;
import io.github.danieltuerk.controlcenter.shared.constrution.Construction;
import io.github.danieltuerk.controlcenter.shared.track.model.BlockStraight;
import io.github.danieltuerk.controlcenter.shared.track.model.BusDataConfiguration;
import io.github.danieltuerk.controlcenter.shared.track.model.TrackBlock;
import io.github.danieltuerk.controlcenter.shared.track.model.TrackBlock.DRIVING_LEVEL_ADJUST_TYPE;
import io.github.danieltuerk.controlcenter.shared.train.Train;
import io.github.danieltuerk.controlcenter.shared.viewer.TrackPartBlockEvent;
import io.github.danieltuerk.selectrix4java.block.FeedbackBlockListener;
import io.github.danieltuerk.selectrix4java.block.FeedbackBlockModule;
import io.github.danieltuerk.selectrix4java.bus.BusAddress;
import io.github.danieltuerk.selectrix4java.device.Device;
import io.github.danieltuerk.selectrix4java.device.DeviceAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FeedbackTrackBlockRegistryTest {

    private static final int TRAIN_ADDRESS = 3;
    private static final long TRAIN_ID = 7L;
    private static final long BLOCK_STRAIGHT_ID = 200L;

    private final EventBroadcaster eventBroadcaster = mock(EventBroadcaster.class);
    private final TrackProvider trackProvider = mock(TrackProvider.class);
    private final BusAddress busAddress = mock(BusAddress.class);
    private final TrainService trainService = mock(TrainService.class);
    private final TrackBlockManager trackBlockManager = mock(TrackBlockManager.class);
    private final Device device = mock(Device.class);
    private final FeedbackBlockModule blockModule = mock(FeedbackBlockModule.class);
    private final Train train = mock(Train.class);

    private FeedbackTrackBlockRegistry registry;

    @BeforeEach
    void setUp() throws DeviceAccessException {
        final var trainManager = mock(TrainManager.class);
        when(train.getId()).thenReturn(TRAIN_ID);
        when(trainManager.getByAddress(TRAIN_ADDRESS)).thenReturn(Optional.of(train));

        final var construction = mock(Construction.class);
        when(construction.getId()).thenReturn(1L);
        final var constructionService = mock(ConstructionService.class);
        when(constructionService.getCurrentConstruction()).thenReturn(Optional.of(construction));

        when(device.isConnected()).thenReturn(true);
        when(device.getFeedbackBlockModule(anyInt(), anyInt(), anyInt())).thenReturn(blockModule);
        when(blockModule.getBusAddress()).thenReturn(busAddress);

        registry = new FeedbackTrackBlockRegistry(eventBroadcaster, trainService, trainManager,
                trackBlockManager, trackProvider, constructionService);
    }

    @Test
    void changedDrivingLevelAdjustmentIsUsedAfterReload() throws DeviceAccessException {
        givenTrackBlock(block(10, DRIVING_LEVEL_ADJUST_TYPE.NONE));
        registry.reload();
        registry.registerListeners(device);
        registeredListener(1).trainEnterBlock(1, TRAIN_ADDRESS, true);
        verify(trainService, never()).updateAutomaticDrivingLevel(any(), anyInt());

        givenTrackBlock(block(10, DRIVING_LEVEL_ADJUST_TYPE.ENTER));
        registry.removeListeners(device);
        registry.reload();
        registry.registerListeners(device);
        registeredListener(2).trainEnterBlock(1, TRAIN_ADDRESS, true);

        verify(trainService).updateAutomaticDrivingLevel(train, 50);
    }

    @Test
    void trainStaysInUnchangedBlockAfterReload() throws DeviceAccessException {
        final var trackBlock = block(10, DRIVING_LEVEL_ADJUST_TYPE.NONE);
        givenTrackBlock(trackBlock);
        registry.reload();
        registry.registerListeners(device);
        registeredListener(1).trainEnterBlock(1, TRAIN_ADDRESS, true);

        givenTrackBlock(block(10, DRIVING_LEVEL_ADJUST_TYPE.EXIT));
        registry.reload();

        assertTrue(registry.isCurrentlyInBlock(TRAIN_ID, trackBlock));
    }

    @Test
    void trainIsRemovedFromBlockWithChangedAddress() throws DeviceAccessException {
        final var trackBlock = block(10, DRIVING_LEVEL_ADJUST_TYPE.NONE);
        givenTrackBlock(trackBlock);
        registry.reload();
        registry.registerListeners(device);
        registeredListener(1).trainEnterBlock(1, TRAIN_ADDRESS, true);

        givenTrackBlock(block(20, DRIVING_LEVEL_ADJUST_TYPE.NONE));
        registry.reload();

        assertFalse(registry.isCurrentlyInBlock(TRAIN_ID, trackBlock));
    }

    @Test
    void alreadyOccupiedBlockIsReportedAfterRegistration() throws DeviceAccessException {
        givenBlockStraight(block(10, DRIVING_LEVEL_ADJUST_TYPE.NONE));
        when(busAddress.getBitState(1)).thenReturn(true);

        registry.reload();
        registry.registerListeners(device);

        verify(eventBroadcaster).fireEvent(new TrackPartBlockEvent(BLOCK_STRAIGHT_ID, true));
    }

    @Test
    void occupiedStateIsNotReportedAgainForUnchangedBlock() throws DeviceAccessException {
        when(busAddress.getBitState(1)).thenReturn(true);
        givenBlockStraight(block(10, DRIVING_LEVEL_ADJUST_TYPE.NONE));
        registry.reload();
        registry.registerListeners(device);

        registry.removeListeners(device);
        registry.reload();
        registry.registerListeners(device);

        verify(eventBroadcaster, times(1)).fireEvent(any());
    }

    private void givenBlockStraight(TrackBlock trackBlock) {
        givenTrackBlock(trackBlock);
        final var blockStraight = new BlockStraight();
        blockStraight.setId(BLOCK_STRAIGHT_ID);
        blockStraight.setMiddleTrackBlock(trackBlock);
        when(trackProvider.getTrack()).thenReturn(List.of(blockStraight));
    }

    private void givenTrackBlock(TrackBlock trackBlock) {
        when(trackBlockManager.fetch(1L)).thenReturn(List.of(trackBlock));
    }

    private FeedbackBlockListener registeredListener(int registrations) {
        final var captor = ArgumentCaptor.forClass(FeedbackBlockListener.class);
        verify(blockModule, times(registrations)).addFeedbackBlockListener(captor.capture());
        return captor.getValue();
    }

    private static TrackBlock block(int address, DRIVING_LEVEL_ADJUST_TYPE adjustType) {
        final var trackBlock = new TrackBlock();
        trackBlock.setId(100L);
        trackBlock.setBlockFunction(new BusDataConfiguration(1, address, 1, true));
        trackBlock.setFeedback(true);
        trackBlock.setDrivingLevelAdjustType(adjustType);
        trackBlock.setForwardDrivingLevelPercent(50);
        return trackBlock;
    }
}
