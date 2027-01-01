package io.github.danieltuerk.controlcenter.persist.entity.track;


import io.github.danieltuerk.controlcenter.persist.entity.AbstractEntity;
import io.github.danieltuerk.controlcenter.shared.track.model.TrackBlock.DRIVING_LEVEL_ADJUST_TYPE;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Block on track as state receiver for a track detector.
 * Detect trains on the {@link BusDataConfigurationEntity}.
 *
 * @author Daniel Tuerk
 */
@Entity
@Table(name = "TRACK_BLOCK")
public class TrackBlockEntity extends AbstractEntity {

    /**
     * Configuration of the detector.
     */
    @ManyToOne(fetch = FetchType.EAGER, cascade = CascadeType.ALL)
    public BusDataConfigurationEntity blockFunction;

    @Column(name = "construction_id", nullable = false)
    public Long constructionId;

    /**
     * Display-name for the block.
     */
    public String name;

    /**
     * Driving level in percent (20-200) of the level of a train which is driving with direction 'forward'.
     * Could be {@code null} to don't change driving level of train.
     */
    public Integer forwardDrivingLevelPercent;

    /**
     * @see #forwardDrivingLevelPercent for 'backward'.
     */
    public Integer backwardDrivingLevelPercent;

    /**
     * Type of the driving level adjustment.
     */
    @Column(nullable = false, columnDefinition = "int default 0")
    @Enumerated(EnumType.ORDINAL)
    public DRIVING_LEVEL_ADJUST_TYPE drivingLevelAdjustType;

    /**
     * Block has feedback function.
     */
    @Column(nullable = false)
    public Boolean feedback;

}
