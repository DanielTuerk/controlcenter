package io.github.danieltuerk.controlcenter.api.train.programmer;

import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Schema(description = "train data of SX1 data")
@Tag(ref = "train-programmer")
public record Sx1TrainDto(int address,
                          boolean twoPartStop,
                          int vmax,
                          int afb,
                          int pulseWidth) implements TrainProgrammerDto {
    @Override
    public ProgrammerFormat type() {
        return ProgrammerFormat.SX1;
    }
}
