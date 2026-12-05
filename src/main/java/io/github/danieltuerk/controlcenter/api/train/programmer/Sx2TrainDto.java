package io.github.danieltuerk.controlcenter.api.train.programmer;

import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.Map;

@Schema(description = "train data of SX2 data")
@Tag(ref = "train-programmer")
public record Sx2TrainDto(Map<Integer, Integer> paValues) implements TrainProgrammerDto {
    @Override
    public ProgrammerFormat type() {
        return ProgrammerFormat.SX2;
    }
}
