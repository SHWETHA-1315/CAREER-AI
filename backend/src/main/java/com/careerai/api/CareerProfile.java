package com.careerai.api;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import java.time.Instant;

@Entity
@Table(name = "career_profiles")
public class CareerProfile {
    @Id
    @Column(length = 320)
    private String email;
    private String name;
    @Column(length = 2048)
    private String picture;
    private Instant updatedAt;

    protected CareerProfile() {}
    public CareerProfile(String email, String name, String picture) {
        this.email = email;
        this.name = name;
        this.picture = picture;
        this.updatedAt = Instant.now();
    }
    public String getEmail() { return email; }
    public String getName() { return name; }
    public String getPicture() { return picture; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void update(String name, String picture) {
        this.name = name;
        this.picture = picture;
        this.updatedAt = Instant.now();
    }
}
