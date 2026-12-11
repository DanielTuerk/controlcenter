package io.github.danieltuerk.controlcenter.api.train.programmer;

import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Schema(description = "use of the auxiliary channel (address of the train + 1) and the function mapping of a SX1 "
        + "decoder, MAPPING_WITHOUT_AUX requires AFB")
@Tag(ref = "train-programmer")
public enum Sx1AuxChannel {
    NONE,
    AUX_WITHOUT_MAPPING,
    AUX_WITH_MAPPING,
    MAPPING_WITHOUT_AUX
}
