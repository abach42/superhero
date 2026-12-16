package com.abach42.superhero.shared.convertion;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.BeanProperty;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ValueDeserializer;

public class PatchFieldDeserializer extends ValueDeserializer<PatchField<?>> {

    private JavaType valueType;

    @Override
    public PatchField<?> deserialize(JsonParser p, DeserializationContext ctxt) {
        // uses inner type (e.g. LocalDate) to parse value
        Object value = ctxt.readValue(p, valueType);
        return PatchField.of(value);
    }

    @Override
    public ValueDeserializer<?> createContextual(DeserializationContext ctxt,
            BeanProperty property) {
        // extracts generic type T from PatchField<T>
        JavaType wrapperType = property.getType();
        PatchFieldDeserializer deserializer = new PatchFieldDeserializer();
        deserializer.valueType = wrapperType.containedType(0);
        return deserializer;
    }
}
