package io.github.danieltuerk.controlcenter.shared.bus;

import io.github.danieltuerk.controlcenter.shared.StateEvent;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * Event for the programmer mode change of the device.
 *
 * @author Daniel Tuerk
 */
@Schema(description = "programmer mode update sent via WebSocket")
@Tag(ref = "websocket")
public record ProgrammerModeEvent(boolean enabled) implements StateEvent {

}
