package com.abach42.superhero.testconfiguration;

import com.abach42.superhero.testconfiguration.serialization.ApplicationUserDtoSerializer;
import com.abach42.superhero.user.ApplicationUserDto;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

/**
 * Configuration class that helps set up a customized Jackson {@link ObjectMapper} for serialization
 * and deserialization. This configuration will only be active under the "test" profile.
 * <br>
 * This class provides a {@link Bean} for the configured {@link ObjectMapper},
 * `superheroObjectMapper`, which can be injected and used in tests to ensure consistent
 * serialization behavior, especially for sensitive data such as passwords.
 * <p>
 * Usage:
 * <br>
 * {@code @Import({ObjectMapperSerializerHelper.class})}
 * {@code @Autowired private ObjectMapper superheroObjectMapper;}
 */
@Profile("test")
@Configuration
public class ObjectMapperSerializerHelper {

    @Bean
    public JsonMapper superheroObjectMapper() {
        SimpleModule simpleModule = new SimpleModule()
                .addSerializer(ApplicationUserDto.class, new ApplicationUserDtoSerializer());

        // Jackson 3 ships java.time and Optional support, no extra modules needed
        return JsonMapper.builder()
                .changeDefaultPropertyInclusion(
                        incl -> incl.withValueInclusion(JsonInclude.Include.ALWAYS))
                .addModule(simpleModule)
                .build();
    }
}
