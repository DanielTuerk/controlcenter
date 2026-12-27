package io.github.danieltuerk.controlcenter.api.device;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

/**
 * @author Daniel Tuerk
 */
public record BusDataDto(@Schema(required = true) int bus,
                         @Schema(required = true) int address,
                         @Schema(required = true) int value) {

}
