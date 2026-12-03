package com.billbridge.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class HmacHasherTest {

    private static final String KEY_A = "a-test-key-that-is-at-least-32-bytes-long";
    private static final String KEY_B = "another-test-key-that-is-32-bytes-or-more";

    @Test
    void isDeterministicForTheSameKeyAndInput() {
        assertThat(new HmacHasher(KEY_A).hash("NP|NATIONAL_ID|1234567890"))
                .isEqualTo(new HmacHasher(KEY_A).hash("NP|NATIONAL_ID|1234567890"))
                .hasSize(64);
    }

    @Test
    void differsAcrossKeysSoALeakedDatabaseAloneCannotBeBruteForced() {
        assertThat(new HmacHasher(KEY_A).hash("1234567890")).isNotEqualTo(new HmacHasher(KEY_B).hash("1234567890"));
    }

    @Test
    void refusesWeakOrMissingKeys() {
        assertThatThrownBy(() -> new HmacHasher("short")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new HmacHasher((String) null)).isInstanceOf(IllegalStateException.class);
    }
}

