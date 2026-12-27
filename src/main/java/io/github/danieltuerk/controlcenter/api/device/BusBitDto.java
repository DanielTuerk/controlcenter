package io.github.danieltuerk.controlcenter.api.device;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

/**
 * @author Daniel Tuerk
 */
public record BusBitDto(@Schema(required = true) int bus,
                        @Schema(required = true) int address,
                        @Schema(required = true) int bit,
                        @Schema(required = true) boolean state) {

}
