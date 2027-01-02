package com.ngl.api.submission;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

/**
 * One row of the {@code entries} table. Every column is named explicitly so the
 * mapping never depends on a naming strategy.
 *
 * <p>Never filled from request JSON: {@link EntryService} copies each field
 * from an {@link EntryRequest} by hand.
 */
@Entity
@Table(name = "entries")
public class Entry {

    // Hibernate creates the UUID before the insert, so it knows the key up front.
    // The column's DEFAULT gen_random_uuid() stays for rows inserted by hand in SQL.
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    // Set by the database (entry_ref(nextval(...))). Hibernate leaves it out of the
    // INSERT and reads it back in the same statement with INSERT ... RETURNING.
    @Generated(event = EventType.INSERT)
    @Column(name = "ref", insertable = false, updatable = false)
    private String ref;

    @Column(name = "season", nullable = false, updatable = false)
    private String season;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "phone_e164", nullable = false)
    private String phoneE164;

    @Column(name = "email")
    private String email;

    @Column(name = "country", nullable = false)
    private String country;

    @Column(name = "city", nullable = false)
    private String city;

    @Column(name = "category", nullable = false)
    private String category;

    @Column(name = "video_url", nullable = false)
    private String videoUrl;

    @Column(name = "video_host", nullable = false)
    private String videoHost;

    @Column(name = "video_id", nullable = false)
    private String videoId;

    @Column(name = "social_handle")
    private String socialHandle;

    @Column(name = "act_description", nullable = false)
    private String actDescription;

    @Column(name = "live_experience", nullable = false)
    private String liveExperience;

    @Column(name = "is_18_plus", nullable = false)
    private boolean is18Plus;

    @Column(name = "consent_original_material", nullable = false)
    private boolean consentOriginalMaterial;

    @Column(name = "consent_filming", nullable = false)
    private boolean consentFilming;

    @Column(name = "consent_contact", nullable = false)
    private boolean consentContact;

    @Column(name = "terms_version", nullable = false, updatable = false)
    private String termsVersion;

    @Column(name = "terms_accepted_at", nullable = false, updatable = false)
    private Instant termsAcceptedAt;

    // HMAC of the sender's IP. Filled from pull request 5.
    @Column(name = "ip_hash")
    private String ipHash;

    @Column(name = "idempotency_key", nullable = false, updatable = false)
    private UUID idempotencyKey;

    // The database starts every entry at 'NEW'. Left updatable: the stage rule
    // in the admin API will change it later.
    @Generated(event = EventType.INSERT)
    @Column(name = "stage", insertable = false)
    private String stage;

    // Optimistic locking: an UPDATE only succeeds if nobody changed the row since it was read.
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    // Owned by the set_updated_at() trigger. Java never writes it, only reads it back.
    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", insertable = false, updatable = false)
    private Instant updatedAt;

    /** For JPA, and for {@link EntryService} in this package. */
    protected Entry() {
    }

    public UUID getId() { return id; }
    public String getRef() { return ref; }
    public String getSeason() { return season; }
    public String getFullName() { return fullName; }
    public String getPhoneE164() { return phoneE164; }
    public String getEmail() { return email; }
    public String getCountry() { return country; }
    public String getCity() { return city; }
    public String getCategory() { return category; }
    public String getVideoUrl() { return videoUrl; }
    public String getVideoHost() { return videoHost; }
    public String getVideoId() { return videoId; }
    public String getSocialHandle() { return socialHandle; }
    public String getActDescription() { return actDescription; }
    public String getLiveExperience() { return liveExperience; }
    public boolean isIs18Plus() { return is18Plus; }
    public boolean isConsentOriginalMaterial() { return consentOriginalMaterial; }
    public boolean isConsentFilming() { return consentFilming; }
    public boolean isConsentContact() { return consentContact; }
    public String getTermsVersion() { return termsVersion; }
    public Instant getTermsAcceptedAt() { return termsAcceptedAt; }
    public String getIpHash() { return ipHash; }
    public UUID getIdempotencyKey() { return idempotencyKey; }
    public String getStage() { return stage; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    // Package-private setters: only code in this package (EntryService) can fill an entry.
    // There are none for id, ref, stage, version, created_at or updated_at.
    void setSeason(String season) { this.season = season; }
    void setFullName(String fullName) { this.fullName = fullName; }
    void setPhoneE164(String phoneE164) { this.phoneE164 = phoneE164; }
    void setEmail(String email) { this.email = email; }
    void setCountry(String country) { this.country = country; }
    void setCity(String city) { this.city = city; }
    void setCategory(String category) { this.category = category; }
    void setVideoUrl(String videoUrl) { this.videoUrl = videoUrl; }
    void setVideoHost(String videoHost) { this.videoHost = videoHost; }
    void setVideoId(String videoId) { this.videoId = videoId; }
    void setSocialHandle(String socialHandle) { this.socialHandle = socialHandle; }
    void setActDescription(String actDescription) { this.actDescription = actDescription; }
    void setLiveExperience(String liveExperience) { this.liveExperience = liveExperience; }
    void setIs18Plus(boolean is18Plus) { this.is18Plus = is18Plus; }
    void setConsentOriginalMaterial(boolean value) { this.consentOriginalMaterial = value; }
    void setConsentFilming(boolean value) { this.consentFilming = value; }
    void setConsentContact(boolean value) { this.consentContact = value; }
    void setTermsVersion(String termsVersion) { this.termsVersion = termsVersion; }
    void setTermsAcceptedAt(Instant termsAcceptedAt) { this.termsAcceptedAt = termsAcceptedAt; }
    void setIdempotencyKey(UUID idempotencyKey) { this.idempotencyKey = idempotencyKey; }
}
