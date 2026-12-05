package io.github.danieltuerk.controlcenter.api.train.programmer;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Schema(description = "value to write into a SX2 decoder parameter")
public record Sx2ValueDto(@Schema(required = true) Integer value) {
}
