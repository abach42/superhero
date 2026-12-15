package com.abach42.superhero.ai;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class QueryTest {

    @Test
    @DisplayName("Should multiply quantity and keep task")
    void shouldMultiplyQuantityAndKeepTask() {
        Query result = new Query("rescue", 5).oversample(2);

        assertThat(result).isEqualTo(new Query("rescue", 10));
    }

    @Test
    @DisplayName("Should round oversampled quantity to nearest")
    void shouldRoundOversampledQuantityToNearest() {
        assertThat(new Query("rescue", 3).oversample(1.4).quantity()).isEqualTo(4);
        assertThat(new Query("rescue", 9).oversample(1.4).quantity()).isEqualTo(13);
        assertThat(new Query("rescue", 3).oversample(1.1).quantity()).isEqualTo(3);
    }
}
