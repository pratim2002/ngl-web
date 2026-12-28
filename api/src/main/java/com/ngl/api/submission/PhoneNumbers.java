package com.ngl.api.submission;

import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberFormat;
import com.google.i18n.phonenumbers.Phonenumber.PhoneNumber;
import java.util.Map;
import java.util.Optional;

/**
 * Turns whatever someone typed into the phone box into one standard form, like +9779841552118.
 */
public final class PhoneNumbers {

    private static final PhoneNumberUtil UTIL = PhoneNumberUtil.getInstance();

    // libphonenumber's code for "no region": only numbers that start with + can parse.
    private static final String NO_REGION = "ZZ";

    // Same limit as the phone field in EntryRequest.
    private static final int MAX_LENGTH = 30;

    // The form's country names, mapped to the region codes libphonenumber uses.
    private static final Map<String, String> REGIONS = Map.ofEntries(
            Map.entry("Nepal", "NP"),
            Map.entry("India", "IN"),
            Map.entry("Australia", "AU"),
            Map.entry("United States", "US"),
            Map.entry("United Kingdom", "GB"),
            Map.entry("UAE", "AE"),
            Map.entry("Qatar", "QA"),
            Map.entry("Malaysia", "MY"),
            Map.entry("South Korea", "KR"),
            Map.entry("Japan", "JP"),
            Map.entry("Canada", "CA"));

    private PhoneNumbers() {
    }

    /**
     * The number in E.164 format, or empty if it isn't a real, valid number. Never throws.
     *
     * @param raw     what the person typed, e.g. "984-155-2118" or "+977 9841552118"
     * @param country the form's country name, used for numbers typed without a +country code
     */
    public static Optional<String> toE164(String raw, String country) {
        if (raw == null || raw.isBlank() || raw.length() > MAX_LENGTH) {
            return Optional.empty();
        }
        // libphonenumber turns letters into keypad digits (1-800-FLOWERS); a form entry shouldn't.
        if (raw.chars().anyMatch(Character::isLetter)) {
            return Optional.empty();
        }
        String region = country == null ? NO_REGION : REGIONS.getOrDefault(country.strip(), NO_REGION);
        try {
            PhoneNumber number = UTIL.parse(raw, region);
            if (!UTIL.isValidNumber(number)) {
                return Optional.empty();
            }
            return Optional.of(UTIL.format(number, PhoneNumberFormat.E164));
        } catch (NumberParseException e) {
            return Optional.empty();
        }
    }
}
