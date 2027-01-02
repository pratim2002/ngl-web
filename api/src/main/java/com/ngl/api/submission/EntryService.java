package com.ngl.api.submission;

import com.ngl.api.common.FieldErrorsException;
import com.ngl.api.common.NglProperties;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Turns a valid {@link EntryRequest} into a saved {@link Entry}.
 *
 * <p>{@code EntryRequest} has already passed Bean Validation. This class does what
 * annotations can't: trims, re-checks lengths after trimming, normalises the phone
 * number, parses the video link, and fills in the fields only the server may set.
 */
@Service
public class EntryService {

    static final String NAME_ERROR = "Name must be 2 to 80 characters";
    static final String EMAIL_ERROR = "Enter a valid email address";
    static final String COUNTRY_ERROR = "Country must be 2 to 60 characters";
    // After trimming, the city can only be too short (empty), never too long.
    static final String CITY_ERROR = "Enter your city";
    static final String PHONE_ERROR =
            "Enter a valid phone number. If you chose Other, start with + and your country code";
    static final String VIDEO_ERROR = "Use a link from YouTube, Instagram, TikTok or Facebook";

    private final EntryRepository entries;
    private final NglProperties ngl;

    public EntryService(EntryRepository entries, NglProperties ngl) {
        this.entries = entries;
        this.ngl = ngl;
    }

    /**
     * Saves the entry and returns its reference, like NGL-000001.
     *
     * @throws FieldErrorsException if an answer is wrong; nothing is saved
     */
    @Transactional
    public String submit(EntryRequest request) {
        String fullName = strip(request.fullName());
        String email = emptyToNull(strip(request.email()));
        String country = strip(request.country());
        String city = strip(request.city());
        String videoUrl = strip(request.videoUrl());
        String socialHandle = emptyToNull(strip(request.socialHandle()));
        String actDescription = strip(request.actDescription());

        // Collect every problem first, so the form can show them all at once.
        // Keys are in form order, because the handler keeps insertion order.
        Map<String, String> errors = new LinkedHashMap<>();
        if (!lengthBetween(fullName, 2, 80)) {
            errors.put("fullName", NAME_ERROR);
        }
        Optional<String> phone = PhoneNumbers.toE164(request.phone(), country);
        if (phone.isEmpty()) {
            errors.put("phone", PHONE_ERROR);
        }
        // ASCII only: Java and Postgres lowercase some non-ASCII letters differently,
        // which would break the database's email = lower(email) check.
        if (email != null && !isAscii(email)) {
            errors.put("email", EMAIL_ERROR);
        }
        if (!lengthBetween(country, 2, 60)) {
            errors.put("country", COUNTRY_ERROR);
        }
        if (!lengthBetween(city, 1, 80)) {
            errors.put("city", CITY_ERROR);
        }
        Optional<VideoLink> video = VideoLinks.parse(videoUrl);
        if (video.isEmpty()) {
            errors.put("videoUrl", VIDEO_ERROR);
        }
        if (!errors.isEmpty()) {
            throw new FieldErrorsException(errors);
        }

        Entry entry = new Entry();
        // From the form, one field at a time.
        entry.setFullName(fullName);
        entry.setPhoneE164(phone.get());
        entry.setEmail(email == null ? null : email.toLowerCase(Locale.ROOT));
        entry.setCountry(country);
        entry.setCity(city);
        entry.setCategory(request.category());
        entry.setVideoUrl(videoUrl);
        entry.setSocialHandle(socialHandle);
        entry.setActDescription(actDescription);
        entry.setLiveExperience(request.liveExperience());
        entry.setIs18Plus(request.is18Plus());
        entry.setConsentOriginalMaterial(request.consentOriginalMaterial());
        entry.setConsentFilming(request.consentFilming());
        entry.setConsentContact(request.consentContact());
        entry.setIdempotencyKey(request.idempotencyKey());
        // Set by the server only.
        entry.setSeason(ngl.season());
        entry.setTermsVersion(ngl.termsVersion());
        entry.setTermsAcceptedAt(Instant.now());
        entry.setVideoHost(video.get().platform());
        entry.setVideoId(video.get().id());

        // Flush now, not at commit: the INSERT has to run before we can read
        // the ref the database generated for it.
        return entries.saveAndFlush(entry).getRef();
    }

    private static String strip(String value) {
        return value == null ? null : value.strip();
    }

    private static String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }

    // Counts characters the way Postgres's char_length does. String.length() counts
    // UTF-16 units, so one emoji would count as 2 and slip past a minimum of 2.
    private static boolean lengthBetween(String value, int min, int max) {
        if (value == null) {
            return false;
        }
        int length = value.codePointCount(0, value.length());
        return length >= min && length <= max;
    }

    private static boolean isAscii(String value) {
        return value.chars().allMatch(c -> c < 128);
    }
}
