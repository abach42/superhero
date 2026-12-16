package com.abach42.superhero.shared.convertion;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

public class PatchFieldSerializer extends ValueSerializer<PatchField<?>> {

    @Override
    public void serialize(PatchField<?> value, JsonGenerator gen, SerializationContext ctxt) {
        if (value.isPresent()) {
            ctxt.writeValue(gen, value.value());
        } else {
            // Missing values are typically omitted by Jackson if configured with @JsonInclude(Include.NON_ABSENT)
            // or if the field itself is null in the DTO.
            // Since records don't support @JsonInclude on components easily in all Jackson versions,
            // and we want to avoid serializing "missing" fields at all:
            gen.writeNull();
        }
    }
}
