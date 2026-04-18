package com.example.app.dto;

import com.example.app.entity.UserBan;
import java.time.LocalDateTime;

public class UserBanDto {
    private Long id;
    private Long bannedUserId;
    private String bannedUsername;
    private LocalDateTime createdAt;

    public static UserBanDto from(UserBan b) {
        UserBanDto d = new UserBanDto();
        d.id = b.getId();
        d.bannedUserId = b.getBanned().getId();
        d.bannedUsername = b.getBanned().getUsername();
        d.createdAt = b.getCreatedAt();
        return d;
    }

    public Long getId() { return id; }
    public Long getBannedUserId() { return bannedUserId; }
    public String getBannedUsername() { return bannedUsername; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
