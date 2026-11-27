package com.ecommerce.platform.theme;

import java.time.Instant;
import java.util.UUID;

import com.ecommerce.platform.store.Store;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "themes")
public class Theme {

    @Id
    private UUID id;

    @OneToOne(optional = false)
    @JoinColumn(name = "store_id", nullable = false, unique = true)
    private Store store;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String name;

    @Pattern(regexp = "^#[0-9A-Fa-f]{6}$")
    @Column(name = "primary_color", length = 7)
    private String primaryColor;

    @Pattern(regexp = "^#[0-9A-Fa-f]{6}$")
    @Column(name = "secondary_color", length = 7)
    private String secondaryColor;

    @Pattern(regexp = "^#[0-9A-Fa-f]{6}$")
    @Column(name = "accent_color", length = 7)
    private String accentColor;

    @Size(max = 100)
    @Column(name = "font_family", length = 100)
    private String fontFamily;

    @Size(max = 2048)
    @Column(name = "logo_url", length = 2048)
    private String logoUrl;

    @Size(max = 2048)
    @Column(name = "favicon_url", length = 2048)
    private String faviconUrl;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Theme() {
    }

    public Theme(Store store, String name) {
        this.store = store;
        this.name = name;
    }

    @PrePersist
    void prepareForInsert() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void updateTimestamp() {
        updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Store getStore() {
        return store;
    }

    public String getName() {
        return name;
    }

    public String getPrimaryColor() {
        return primaryColor;
    }

    public void setPrimaryColor(String primaryColor) {
        this.primaryColor = primaryColor;
    }

    public String getSecondaryColor() {
        return secondaryColor;
    }

    public void setSecondaryColor(String secondaryColor) {
        this.secondaryColor = secondaryColor;
    }

    public String getAccentColor() {
        return accentColor;
    }

    public void setAccentColor(String accentColor) {
        this.accentColor = accentColor;
    }

    public String getFontFamily() {
        return fontFamily;
    }

    public void setFontFamily(String fontFamily) {
        this.fontFamily = fontFamily;
    }

    public String getLogoUrl() {
        return logoUrl;
    }

    public void setLogoUrl(String logoUrl) {
        this.logoUrl = logoUrl;
    }

    public String getFaviconUrl() {
        return faviconUrl;
    }

    public void setFaviconUrl(String faviconUrl) {
        this.faviconUrl = faviconUrl;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
