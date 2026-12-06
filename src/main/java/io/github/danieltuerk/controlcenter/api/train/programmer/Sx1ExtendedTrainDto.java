package io.github.danieltuerk.controlcenter.api.train.programmer;

import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Schema(description = "train data of SX1 extended data. The Doehler & Haass decoder overwrites its SX1 base data when "
        + "they are read or written, so write the base data again afterwards.")
@Tag(ref = "train-programmer")
public record Sx1ExtendedTrainDto(@Schema(description = "swap the rail connections") boolean swapRailConnection,
                                  @Schema(description = "swap the motor connections") boolean swapEngineConnection,
                                  @Schema(description = "swap the light connections") boolean swapLightConnection,
                                  @Schema(description = "automatic acceleration and braking control (AFB) is active")
                                  boolean afb,
                                  Sx1AuxChannel auxChannel,
                                  @Schema(description = "variant of the motor control, 1 = by parameter 56 ff, "
                                          + "2 = hard, 3 = soft, 4 = very soft", minimum = "1", maximum = "4")
                                  int ruleVariant) implements TrainProgrammerDto {
    @Override
    public ProgrammerFormat type() {
        return ProgrammerFormat.SX1_EXTENDED;
    }
}
