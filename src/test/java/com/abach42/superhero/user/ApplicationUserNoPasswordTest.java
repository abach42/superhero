package com.abach42.superhero.user;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

import com.abach42.superhero.superhero.SuperheroDto;
import com.abach42.superhero.testconfiguration.TestStubs;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Tags;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

@Tags(value = {@Tag("unit"), @Tag("user")})
public class ApplicationUserNoPasswordTest {

    @Test
    @DisplayName("Should serialize SuperheroDto correctly - no password")
    void shouldSerializeSuperheroDto() throws Exception {
        SuperheroDto dto = TestStubs.getSuperheroDtoStubWithPassword();

        // Jackson 3 ships java.time and Optional support and writes dates as ISO strings by default
        String json = JsonMapper.builder()
                .changeDefaultPropertyInclusion(
                        incl -> incl.withValueInclusion(JsonInclude.Include.NON_NULL))
                .build()
                .writeValueAsString(dto);

        assertThat(json).doesNotContain("password");
        assertThat(json).doesNotContain("bar");
    }
}