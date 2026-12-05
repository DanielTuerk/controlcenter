package io.github.danieltuerk.controlcenter.api.train.programmer;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes({
    @JsonSubTypes.Type(value = Sx1TrainDto.class, name = "SX1"),
    @JsonSubTypes.Type(value = Sx1ExtendedTrainDto.class, name = "SX1_EXTENDED"),
    @JsonSubTypes.Type(value = Sx2TrainDto.class, name = "SX2")
})
public sealed interface TrainProgrammerDto permits Sx1ExtendedTrainDto, Sx1TrainDto, Sx2TrainDto {
    @Schema(required = true)
    ProgrammerFormat type();
}
