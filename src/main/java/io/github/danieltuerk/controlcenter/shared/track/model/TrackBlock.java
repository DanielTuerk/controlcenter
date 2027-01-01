package io.github.danieltuerk.controlcenter.shared.track.model;

import io.quarkus.runtime.util.StringUtil;
import lombok.Getter;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

/**
 * @author Daniel Tuerk
 */
@Getter
public class TrackBlock extends AbstractDto {

    public static final int MIN_DRIVING_LEVEL_PERCENT = 20;
    public static final int MAX_DRIVING_LEVEL_PERCENT = 200;

    private BusDataConfiguration blockFunction;
    @Setter
    private String name;
    /**
     * Driving level in percent of the level of the train, {@code null} to keep the level.
     */
    @Setter
    @Schema(minimum = "" + MIN_DRIVING_LEVEL_PERCENT, maximum = "" + MAX_DRIVING_LEVEL_PERCENT)
    private Integer forwardDrivingLevelPercent;
    /**
     * @see #forwardDrivingLevelPercent for 'backward'.
     */
    @Setter
    @Schema(minimum = "" + MIN_DRIVING_LEVEL_PERCENT, maximum = "" + MAX_DRIVING_LEVEL_PERCENT)
    private Integer backwardDrivingLevelPercent;
    @Setter
    private DRIVING_LEVEL_ADJUST_TYPE drivingLevelAdjustType;

    @Setter
    private Boolean feedback;

    public void setBlockFunction(BusDataConfiguration blockFunction) {
        if (blockFunction != null) {
            // TODO
            blockFunction.setBus(1);
        }
        this.blockFunction = blockFunction;
    }

    @Override
    public String toString() {
        return "TrackBlock{" + "blockFunction=" + blockFunction
            + ", name='" + name + '\''
                + ", forwardDrivingLevelPercent=" + forwardDrivingLevelPercent
                + ", backwardDrivingLevelPercent=" + backwardDrivingLevelPercent
            + ", drivingLevelAdjustType=" + drivingLevelAdjustType
            + ", feedback=" + feedback
            + '}';
    }

    public String getDisplayValue() {
        return (StringUtil.isNullOrEmpty(name) ? "-" : name) + " (" + (blockFunction != null ? String
            .valueOf(blockFunction.getAddress()) : "-") + ", " + (blockFunction != null ? blockFunction.getBit()
            : "-") + ")";
    }

    public enum DRIVING_LEVEL_ADJUST_TYPE {
        /**
         * No adjustment.
         */
        NONE, /**
         * Adjust on entering the block.
         */
        ENTER, /**
         * Adjust after leaving the block
         */
        EXIT
    }
}
