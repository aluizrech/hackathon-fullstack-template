package com.example.app.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "room_bans",
       uniqueConstraints = @UniqueConstraint(columnNames = {"room_id", "user_id"}))
public class RoomBan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private ChatRoom room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User bannedUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "banned_by_id", nullable = false)
    private User bannedBy;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public ChatRoom getRoom() { return room; }
    public void setRoom(ChatRoom room) { this.room = room; }
    public User getBannedUser() { return bannedUser; }
    public void setBannedUser(User bannedUser) { this.bannedUser = bannedUser; }
    public User getBannedBy() { return bannedBy; }
    public void setBannedBy(User bannedBy) { this.bannedBy = bannedBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
