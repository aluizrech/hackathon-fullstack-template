package com.example.app.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_bans", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"banner_id", "banned_id"})
})
public class UserBan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "banner_id", nullable = false)
    private User banner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "banned_id", nullable = false)
    private User banned;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public User getBanner() { return banner; }
    public void setBanner(User banner) { this.banner = banner; }
    public User getBanned() { return banned; }
    public void setBanned(User banned) { this.banned = banned; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
