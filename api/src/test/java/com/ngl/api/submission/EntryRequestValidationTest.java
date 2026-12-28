package com.ngl.api.submission;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class EntryRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    /** A complete, valid entry, with three things we can vary per test. */
    private static EntryRequest entry(String email, String category, Boolean consentFilming) {
        return new EntryRequest(
                "Bikash Tamang", "9841552118", email, "Nepal", "Kathmandu",
                category, "https://www.youtube.com/watch?v=abc123", null,
                "Beatbox with live looping", "few",
                true, true, consentFilming, true,
                UUID.randomUUID(), null, null);
    }

    /** The names of every field that broke a rule. */
    private static Set<String> brokenFields(EntryRequest request) {
        return validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    @Test
    void aCompleteEntryIsValid() {
        assertThat(brokenFields(entry(null, "odd_skills", true))).isEmpty();
    }

    @Test
    void anEmptyEntryFlagsEveryRequiredField() {
        EntryRequest empty = new EntryRequest(null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null);

        assertThat(brokenFields(empty)).containsExactlyInAnyOrder(
                "fullName", "phone", "country", "city", "category", "videoUrl",
                "actDescription", "liveExperience", "is18Plus", "consentOriginalMaterial",
                "consentFilming", "consentContact", "idempotencyKey");
    }

    @Test
    void anUntickedConsentIsRejected() {
        assertThat(brokenFields(entry(null, "odd_skills", false))).containsExactly("consentFilming");
    }

    @Test
    void anUnknownCategoryIsRejected() {
        assertThat(brokenFields(entry(null, "juggling", true))).containsExactly("category");
    }

    @Test
    void aBadEmailIsRejectedButNoEmailIsFine() {
        assertThat(brokenFields(entry("not-an-email", "odd_skills", true))).containsExactly("email");
        assertThat(brokenFields(entry(null, "odd_skills", true))).isEmpty();
    }
}
