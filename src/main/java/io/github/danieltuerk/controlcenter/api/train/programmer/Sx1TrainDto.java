package io.github.danieltuerk.controlcenter.api.train.programmer;

import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Schema(description = "train data of SX1 data")
@Tag(ref = "train-programmer")
public record Sx1TrainDto(@Schema(required = true) int address,
                          @Schema(required = true) boolean twoPartStop,
                          @Schema(required = true) int vmax,
                          @Schema(required = true) int afb,
                          @Schema(required = true) int pulseWidth) implements TrainProgrammerDto {
    @Override
    public ProgrammerFormat type() {
        return ProgrammerFormat.SX1;
    }
}
