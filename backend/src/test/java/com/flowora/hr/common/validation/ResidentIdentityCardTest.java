package com.flowora.hr.common.validation;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ResidentIdentityCardTest {
    @Test
    void acceptsAValidCardAndNormalizesLowercaseX() {
        assertThat(ResidentIdentityCard.isValid("11010519491231002x")).isTrue();
        assertThat(ResidentIdentityCard.normalize("11010519491231002x")).isEqualTo("11010519491231002X");
    }

    @Test
    void rejectsInvalidLengthDateAndChecksum() {
        assertThat(ResidentIdentityCard.isValid("11010519491231002")).isFalse();
        assertThat(ResidentIdentityCard.isValid("11010519490231002X")).isFalse();
        assertThat(ResidentIdentityCard.isValid("110105194912310021")).isFalse();
    }
}
