package com.ngl.api.submission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ngl.api.TestcontainersConfiguration;
import java.sql.Timestamp;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * The whole path: HTTP request → validation → service → Postgres (in Docker) → response.
 * Rows are read back with plain SQL by column name, so a wrong @Column mapping fails here
 * even if the entity's getters look right.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class EntrySubmissionIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void emptyTheTable() {
        jdbc.sql("TRUNCATE entries CASCADE").update();
    }

    private static String body(String phone, String email, UUID idempotencyKey) {
        return """
                {
                  "fullName": "  Bikash Tamang ",
                  "phone": "%s",
                  "email": "%s",
                  "country": "Nepal",
                  "city": "Kathmandu",
                  "category": "music",
                  "videoUrl": "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                  "socialHandle": "",
                  "actDescription": "Beatbox with live looping",
                  "liveExperience": "few",
                  "is18Plus": true,
                  "consentOriginalMaterial": true,
                  "consentFilming": true,
                  "consentContact": true,
                  "idempotencyKey": "%s"
                }
                """.formatted(phone, email, idempotencyKey);
    }

    private ResultActions submit(String json) throws Exception {
        return mvc.perform(post("/api/v1/entries").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long rowCount() {
        return jdbc.sql("SELECT count(*) FROM entries").query(Long.class).single();
    }

    @Test
    void validEntryIsSavedAndItsRefReturned() throws Exception {
        UUID key = UUID.randomUUID();

        String response = submit(body("984-155-2118", "Bikash@Example.com", key))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ref").value(matchesPattern("NGL-\\d{6,}")))
                .andReturn().getResponse().getContentAsString();

        Map<String, Object> row = jdbc.sql("SELECT * FROM entries").query().singleRow();
        assertThat(response).isEqualTo("{\"ref\":\"" + row.get("ref") + "\"}");
        assertThat(row.get("id")).isInstanceOf(UUID.class);
        assertThat(row.get("season")).isEqualTo("2026-27");
        assertThat(row.get("full_name")).isEqualTo("Bikash Tamang");
        assertThat(row.get("phone_e164")).isEqualTo("+9779841552118");
        assertThat(row.get("email")).isEqualTo("bikash@example.com");
        assertThat(row.get("country")).isEqualTo("Nepal");
        assertThat(row.get("city")).isEqualTo("Kathmandu");
        assertThat(row.get("category")).isEqualTo("music");
        assertThat(row.get("video_url")).isEqualTo("https://www.youtube.com/watch?v=dQw4w9WgXcQ");
        assertThat(row.get("video_host")).isEqualTo("youtube");
        assertThat(row.get("video_id")).isEqualTo("dQw4w9WgXcQ");
        assertThat(row.get("social_handle")).isNull();
        assertThat(row.get("act_description")).isEqualTo("Beatbox with live looping");
        assertThat(row.get("live_experience")).isEqualTo("few");
        assertThat(row.get("is_18_plus")).isEqualTo(true);
        assertThat(row.get("consent_original_material")).isEqualTo(true);
        assertThat(row.get("consent_filming")).isEqualTo(true);
        assertThat(row.get("consent_contact")).isEqualTo(true);
        assertThat(row.get("terms_version")).isEqualTo("v1.0-2026-09");
        assertThat(row.get("terms_accepted_at")).isInstanceOf(Timestamp.class);
        assertThat(row.get("ip_hash")).isNull();
        assertThat(row.get("idempotency_key")).isEqualTo(key);
        assertThat(row.get("stage")).isEqualTo("NEW");
        assertThat(row.get("version")).isEqualTo(0L);
        assertThat(row.get("created_at")).isInstanceOf(Timestamp.class);
        assertThat(row.get("updated_at")).isInstanceOf(Timestamp.class);
    }

    @Test
    void badPhoneIsRefusedAndNothingIsSaved() throws Exception {
        submit(body("12345", "bikash@example.com", UUID.randomUUID()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Some answers need fixing"))
                .andExpect(jsonPath("$.fields.phone").value(
                        "Enter a valid phone number. If you chose Other, start with + and your country code"));

        assertThat(rowCount()).isZero();
    }

    @Test
    void samePhoneTwiceGivesAPlainServerErrorWithoutThePhoneNumber(CapturedOutput output) throws Exception {
        // Until pull request 4 turns this into a 409, a duplicate falls through to the catch-all.
        // Two spellings of the same number: both normalise to +9779841552118.
        submit(body("9841552118", "bikash@example.com", UUID.randomUUID()))
                .andExpect(status().isCreated());

        String response = submit(body("+977 984-155-2118", "bikash@example.com", UUID.randomUUID()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value(
                        "Something went wrong on our side. Please try again in a minute."))
                .andReturn().getResponse().getContentAsString();

        String[] personalData = {"9841552118", "+977 984-155-2118", "+9779841552118", "bikash@example.com"};
        assertThat(response).doesNotContain(personalData).doesNotContain("entries_one_per_phone");
        // The error was logged, but with no personal data in it. Without
        // logServerErrorDetail=false, Postgres's "Key (season, phone_e164)=(...)" detail
        // would be in the logged exception and this would fail.
        assertThat(output).contains("Unexpected error").doesNotContain(personalData);
        assertThat(rowCount()).isEqualTo(1);
    }

    @Test
    void databaseRefusesAnUppercaseEmail() {
        // Bypasses the service on purpose: this checks the safety net in V1 itself.
        assertThatThrownBy(() -> jdbc.sql("""
                        INSERT INTO entries (season, full_name, phone_e164, email, country, city, category,
                            video_url, video_host, video_id, act_description, live_experience,
                            is_18_plus, consent_original_material, consent_filming, consent_contact,
                            terms_version, terms_accepted_at, idempotency_key)
                        VALUES ('2026-27', 'Bikash Tamang', '+9779841552118', 'Bikash@example.com', 'Nepal',
                            'Kathmandu', 'music', 'https://youtu.be/dQw4w9WgXcQ', 'youtube', 'dQw4w9WgXcQ',
                            'Beatbox', 'few', true, true, true, true, 'v1.0-2026-09', now(), gen_random_uuid())
                        """).update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void springRequestErrorsKeepTheirStatus() throws Exception {
        // The catch-all handler must not turn "wrong method" into a 500.
        mvc.perform(get("/api/v1/entries")).andExpect(status().isMethodNotAllowed());
    }
}
