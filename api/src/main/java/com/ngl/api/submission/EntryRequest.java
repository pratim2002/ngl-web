package com.ngl.api.submission;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * Exactly what the audition form is allowed to send. Nothing else can come in.
 */
public record EntryRequest(

        @NotBlank(message = "Enter your full name")
        @Size(min = 2, max = 80, message = "Name must be 2 to 80 characters")
        String fullName,

        @NotBlank(message = "Enter a phone number")
        @Size(max = 30, message = "Phone number is too long")
        String phone,

        @Email(message = "Enter a valid email address")
        @Size(max = 254, message = "Email is too long")
        String email,

        @NotBlank(message = "Choose your country")
        @Size(min = 2, max = 60, message = "Country must be 2 to 60 characters")
        String country,

        @NotBlank(message = "Enter your city")
        @Size(max = 80, message = "City must be at most 80 characters")
        String city,

        @NotBlank(message = "Choose a category")
        @Pattern(regexp = "standup|music|dance|rap_spoken_word|magic|impressions|odd_skills|other",
                message = "Choose a category from the list")
        String category,

        @NotBlank(message = "Paste a link to your video")
        @Size(max = 500, message = "Video link is too long")
        String videoUrl,

        @Size(max = 60, message = "Handle must be at most 60 characters")
        String socialHandle,

        @NotBlank(message = "Describe your act")
        @Size(max = 400, message = "Description must be at most 400 characters")
        String actDescription,

        @NotBlank(message = "Tell us about your live experience")
        @Pattern(regexp = "never|few|regularly|professional",
                message = "Choose an option from the list")
        String liveExperience,

        @NotNull(message = "You must be 18 or over to enter")
        @AssertTrue(message = "You must be 18 or over to enter")
        Boolean is18Plus,

        @NotNull(message = "Confirm the act is your own original work")
        @AssertTrue(message = "Confirm the act is your own original work")
        Boolean consentOriginalMaterial,

        @NotNull(message = "Agree to be filmed and published")
        @AssertTrue(message = "Agree to be filmed and published")
        Boolean consentFilming,

        @NotNull(message = "Agree to be contacted about the show")
        @AssertTrue(message = "Agree to be contacted about the show")
        Boolean consentContact,

        @NotNull(message = "Missing form key, please reload the page")
        UUID idempotencyKey,

        // Checked against Cloudflare in pull request 5.
        String turnstileToken,

        // Honeypot: a hidden field real people never fill in. Handled in pull request 5.
        String website
) {
}