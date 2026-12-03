package com.example.studyhub.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String fullName;
    @Column(unique = true, nullable = false)
    private String email;
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    private Role role = Role.STUDENT;
    private boolean enabled = true;
    private int points = 0;
    private LocalDateTime createdAt = LocalDateTime.now();

    public boolean isAdmin() { return role == Role.ADMIN; }

    /** Badge title shown next to the name, derived from points. */
    public String getBadge() {
        if (points >= 150) return "Top Mentor";
        if (points >= 60) return "Scholar";
        if (points >= 20) return "Contributor";
        return "Newcomer";
    }

    public String getInitial() {
        return (fullName == null || fullName.isBlank()) ? "?" : fullName.substring(0, 1).toUpperCase();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
