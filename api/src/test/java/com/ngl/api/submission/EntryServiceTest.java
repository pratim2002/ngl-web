package com.ngl.api.submission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ngl.api.common.FieldErrorsException;
import com.ngl.api.common.NglProperties;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** The service on its own: no Spring, no database. The repository is a mock. */
class EntryServiceTest {

    private static final UUID KEY = UUID.fromString("7d444840-9dc0-11d1-b245-5ffdce74fad2");

    private EntryRepository repository;
    private EntryService service;

    @BeforeEach
    void setUp() {
        repository = mock(EntryRepository.class);
        // saveAndFlush hands back the same entity, as JPA does for a new one.
        when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        service = new EntryService(repository, new NglProperties("2026-27", "v1.0-2026-09"));
    }

    /** A valid request; each test changes only what it's about. */
    private static EntryRequest request(String fullName, String phone, String email, String country,
                                        String city, String videoUrl, String socialHandle) {
        return new EntryRequest(
                fullName, phone, email, country, city,
                "music", videoUrl, socialHandle,
                "Beatbox with live looping", "few",
                true, true, true, true,
                KEY, null, null);
    }

    private static EntryRequest valid() {
        return request("Bikash Tamang", "9841552118", "bikash@example.com", "Nepal", "Kathmandu",
                "https://www.youtube.com/watch?v=dQw4w9WgXcQ", "@bikashbeats");
    }

    private Entry saved() {
        ArgumentCaptor<Entry> captor = ArgumentCaptor.forClass(Entry.class);
        verify(repository).saveAndFlush(captor.capture());
        return captor.getValue();
    }

    private Map<String, String> fieldErrors(EntryRequest request) {
        try {
            service.submit(request);
        } catch (FieldErrorsException e) {
            verify(repository, never()).saveAndFlush(any());
            return e.fields();
        }
        throw new AssertionError("Expected field errors, but the entry was accepted");
    }

    @Test
    void everyAnswerLandsInItsOwnField() {
        service.submit(valid());

        Entry entry = saved();
        assertThat(entry.getFullName()).isEqualTo("Bikash Tamang");
        assertThat(entry.getPhoneE164()).isEqualTo("+9779841552118");
        assertThat(entry.getEmail()).isEqualTo("bikash@example.com");
        assertThat(entry.getCountry()).isEqualTo("Nepal");
        assertThat(entry.getCity()).isEqualTo("Kathmandu");
        assertThat(entry.getCategory()).isEqualTo("music");
        assertThat(entry.getVideoUrl()).isEqualTo("https://www.youtube.com/watch?v=dQw4w9WgXcQ");
        assertThat(entry.getSocialHandle()).isEqualTo("@bikashbeats");
        assertThat(entry.getActDescription()).isEqualTo("Beatbox with live looping");
        assertThat(entry.getLiveExperience()).isEqualTo("few");
        assertThat(entry.isIs18Plus()).isTrue();
        assertThat(entry.isConsentOriginalMaterial()).isTrue();
        assertThat(entry.isConsentFilming()).isTrue();
        assertThat(entry.isConsentContact()).isTrue();
        assertThat(entry.getIdempotencyKey()).isEqualTo(KEY);
    }

    @Test
    void serverOnlyFieldsAreSetByTheServer() {
        Instant before = Instant.now();
        service.submit(valid());
        Instant after = Instant.now();

        Entry entry = saved();
        assertThat(entry.getSeason()).isEqualTo("2026-27");
        assertThat(entry.getTermsVersion()).isEqualTo("v1.0-2026-09");
        assertThat(entry.getTermsAcceptedAt()).isBetween(before, after);
        assertThat(entry.getVideoHost()).isEqualTo("youtube");
        assertThat(entry.getVideoId()).isEqualTo("dQw4w9WgXcQ");
        assertThat(entry.getIpHash()).isNull();
        // Left for the database to fill.
        assertThat(entry.getRef()).isNull();
        assertThat(entry.getStage()).isNull();
        assertThat(entry.getCreatedAt()).isNull();
        assertThat(entry.getUpdatedAt()).isNull();
    }

    @Test
    void textAnswersAreTrimmed() {
        service.submit(request("  Bikash Tamang  ", " 9841552118 ", "  bikash@example.com ", " Nepal ",
                "  Kathmandu ", "  https://www.youtube.com/watch?v=dQw4w9WgXcQ  ", "  @bikashbeats  "));

        Entry entry = saved();
        assertThat(entry.getFullName()).isEqualTo("Bikash Tamang");
        assertThat(entry.getPhoneE164()).isEqualTo("+9779841552118");
        assertThat(entry.getEmail()).isEqualTo("bikash@example.com");
        assertThat(entry.getCountry()).isEqualTo("Nepal");
        assertThat(entry.getCity()).isEqualTo("Kathmandu");
        assertThat(entry.getVideoUrl()).isEqualTo("https://www.youtube.com/watch?v=dQw4w9WgXcQ");
        assertThat(entry.getSocialHandle()).isEqualTo("@bikashbeats");
    }

    @Test
    void emailIsStoredLowercase() {
        service.submit(request("Bikash Tamang", "9841552118", "Bikash.Tamang@Example.COM", "Nepal",
                "Kathmandu", "https://www.youtube.com/watch?v=dQw4w9WgXcQ", null));

        assertThat(saved().getEmail()).isEqualTo("bikash.tamang@example.com");
    }

    @Test
    void blankOptionalAnswersAreStoredAsNull() {
        service.submit(request("Bikash Tamang", "9841552118", "  ", "Nepal", "Kathmandu",
                "https://www.youtube.com/watch?v=dQw4w9WgXcQ", ""));

        Entry entry = saved();
        assertThat(entry.getEmail()).isNull();
        assertThat(entry.getSocialHandle()).isNull();
    }

    @Test
    void emailWithANonAsciiCharacterIsRefused() {
        Map<String, String> errors = fieldErrors(request("Bikash Tamang", "9841552118", "b\u0130kash@example.com",
                "Nepal", "Kathmandu", "https://www.youtube.com/watch?v=dQw4w9WgXcQ", null));

        assertThat(errors).containsExactly(Map.entry("email", "Enter a valid email address"));
    }

    @Test
    void badPhoneNumberIsAFieldError() {
        Map<String, String> errors = fieldErrors(request("Bikash Tamang", "12345", null, "Nepal",
                "Kathmandu", "https://www.youtube.com/watch?v=dQw4w9WgXcQ", null));

        assertThat(errors).containsExactly(Map.entry("phone",
                "Enter a valid phone number. If you chose Other, start with + and your country code"));
    }

    @Test
    void badVideoLinkIsAFieldError() {
        Map<String, String> errors = fieldErrors(request("Bikash Tamang", "9841552118", null, "Nepal",
                "Kathmandu", "https://vimeo.com/123456", null));

        assertThat(errors).containsExactly(Map.entry("videoUrl",
                "Use a link from YouTube, Instagram, TikTok or Facebook"));
    }

    @Test
    void badPhoneAndBadLinkAreReportedTogether() {
        Map<String, String> errors = fieldErrors(request("Bikash Tamang", "12345", null, "Nepal",
                "Kathmandu", "http://www.youtube.com/watch?v=dQw4w9WgXcQ", null));

        assertThat(errors).containsOnlyKeys("phone", "videoUrl");
    }

    @Test
    void nameAndCountryTooShortOnceTrimmed() {
        // " a " passes the request's 2-character minimum, but only "a" would be stored.
        Map<String, String> errors = fieldErrors(request(" a ", "+9779841552118", null, " N ",
                "Kathmandu", "https://www.youtube.com/watch?v=dQw4w9WgXcQ", null));

        assertThat(errors).containsExactly(
                Map.entry("fullName", "Name must be 2 to 80 characters"),
                Map.entry("country", "Country must be 2 to 60 characters"));
    }

    @Test
    void cityOfOnlyUnicodeSpacesIsRefused() {
        // U+3000 is an ideographic space: @NotBlank's trim() keeps it, strip() removes it.
        Map<String, String> errors = fieldErrors(request("Bikash Tamang", "9841552118", null, "Nepal",
                "\u3000", "https://www.youtube.com/watch?v=dQw4w9WgXcQ", null));

        assertThat(errors).containsExactly(Map.entry("city", "Enter your city"));
    }

    @Test
    void singleEmojiNameIsTooShort() {
        // One emoji is two Java chars but one character to Postgres.
        Map<String, String> errors = fieldErrors(request("\uD83D\uDE00", "9841552118", null, "Nepal",
                "Kathmandu", "https://www.youtube.com/watch?v=dQw4w9WgXcQ", null));

        assertThat(errors).containsExactly(Map.entry("fullName", "Name must be 2 to 80 characters"));
    }
}
