package io.github.danieltuerk.controlcenter.api.train.programmer;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Schema(description = "firmware version of the FCC central unit")
public record FirmwareVersionDto(@Schema(required = true, description = "main version number") int major,
                                 @Schema(required = true, description = "secondary version number") int minor,
                                 @Schema(required = true, description = "formatted version, e.g. 1.05") String version) {
}
