package io.github.danieltuerk.controlcenter.api.train.programmer;

import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Schema(description = "format for train data")
@Tag(ref = "train-programmer")
public enum ProgrammerFormat {
    SX1,
    SX1_EXTENDED,
    SX2
}