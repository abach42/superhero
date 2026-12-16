package com.abach42.superhero.testconfiguration.serialization;

import com.abach42.superhero.user.ApplicationUserDto;
import org.springframework.context.annotation.Profile;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

/**
 * Custom serializer for the {@link ApplicationUserDto} class, to overcome password hiding in tests
 * for input. Be careful in usage, normally passwords have to be hidden. <br/> This class is
 * utilized in the configuration class where the Jackson {@link ObjectMapper} is set up with this
 * custom serializer for handling {@link ApplicationUserDto} objects.
 */
@Profile("test")
public class ApplicationUserDtoSerializer extends ValueSerializer<ApplicationUserDto> {

    @Override
    public void serialize(ApplicationUserDto value, JsonGenerator gen,
            SerializationContext ctxt) {
        gen.writeStartObject();
        gen.writeStringProperty("email", value.email());
        gen.writeStringProperty("password", value.password());
        gen.writeStringProperty("role", value.role().name());
        gen.writeEndObject();
    }
}
