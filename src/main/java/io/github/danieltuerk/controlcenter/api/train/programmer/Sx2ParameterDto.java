package io.github.danieltuerk.controlcenter.api.train.programmer;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Schema(description = "value of a single SX2 decoder parameter")
public record Sx2ParameterDto(@Schema(required = true) int parameter,
                              @Schema(required = true) int value) {
}
