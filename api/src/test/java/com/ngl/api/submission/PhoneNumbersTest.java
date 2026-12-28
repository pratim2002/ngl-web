package com.ngl.api.submission;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PhoneNumbersTest {

    @ParameterizedTest
    @ValueSource(strings = {"9841552118", "984-155-2118", "+977 9841552118", "00977 9841552118"})
    void nepaliNumbersInAnyCommonShapeBecomeE164(String raw) {
        assertThat(PhoneNumbers.toE164(raw, "Nepal")).contains("+9779841552118");
    }

    @Test
    void anAustralianMobileWithItsTrunkZeroBecomesE164() {
        assertThat(PhoneNumbers.toE164("0412 330 871", "Australia")).contains("+61412330871");
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345", "call me maybe", "98415FLOWER", "   "})
    @NullAndEmptySource
    void junkIsRejected(String raw) {
        assertThat(PhoneNumbers.toE164(raw, "Nepal")).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(nullValues = "NULL", value = {"Other", "Narnia", "NULL"})
    void withoutAKnownCountryALocalNumberIsRejected(String country) {
        assertThat(PhoneNumbers.toE164("9841552118", country)).isEmpty();
    }

    @Test
    void withoutAKnownCountryAFullInternationalNumberStillWorks() {
        assertThat(PhoneNumbers.toE164("+977 9841552118", "Other")).contains("+9779841552118");
    }
}
