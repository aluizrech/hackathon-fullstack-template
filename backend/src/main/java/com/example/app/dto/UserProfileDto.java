package com.example.app.dto;

import java.time.LocalDateTime;

public class UserProfileDto {
    private Long id;
    private String username;
    private String email;
    private LocalDateTime createdAt;
    private LocalDateTime lastActivity;
    private long activeSessions;
    private long roomsCount;
    private long messagesCount;
    private long friendsCount;

    public UserProfileDto(Long id, String username, String email, LocalDateTime createdAt,
                          LocalDateTime lastActivity, long activeSessions,
                          long roomsCount, long messagesCount, long friendsCount) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.createdAt = createdAt;
        this.lastActivity = lastActivity;
        this.activeSessions = activeSessions;
        this.roomsCount = roomsCount;
        this.messagesCount = messagesCount;
        this.friendsCount = friendsCount;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getLastActivity() { return lastActivity; }
    public long getActiveSessions() { return activeSessions; }
    public long getRoomsCount() { return roomsCount; }
    public long getMessagesCount() { return messagesCount; }
    public long getFriendsCount() { return friendsCount; }
}
