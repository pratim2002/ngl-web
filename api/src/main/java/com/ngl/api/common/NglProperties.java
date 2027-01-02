package com.ngl.api.common;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * The show's own settings, from the {@code ngl.*} section of application.yaml.
 * Validated at startup: the API refuses to start if either value is missing.
 */
@Validated
@ConfigurationProperties("ngl")
public record NglProperties(

        /** The season every new entry belongs to, e.g. "2026-27". */
        @NotBlank String season,

        /** The version of the terms an applicant accepts by submitting, e.g. "v1.0-2026-09". */
        @NotBlank String termsVersion
) {
}
