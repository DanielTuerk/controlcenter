package io.github.danieltuerk.controlcenter.api.train.programmer;

import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Schema(description = "train data of SX1 extended data")
@Tag(ref = "train-programmer")
public record Sx1ExtendedTrainDto(boolean swapRailConnection,
                                  boolean swapEngineConnection,
                                  boolean swapLightConnection,
                                  boolean afbOnlyInBreakingSection,
                                  int ruleVariant) implements TrainProgrammerDto {
    @Override
    public ProgrammerFormat type() {
        return ProgrammerFormat.SX1_EXTENDED;
    }
}
