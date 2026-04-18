package com.example.app.dto;

import com.example.app.entity.RoomBan;
import java.time.LocalDateTime;

public class RoomBanDto {
    private Long id;
    private Long userId;
    private String username;
    private Long bannedById;
    private String bannedByUsername;
    private LocalDateTime createdAt;

    public static RoomBanDto from(RoomBan ban) {
        RoomBanDto d = new RoomBanDto();
        d.id = ban.getId();
        d.userId = ban.getBannedUser().getId();
        d.username = ban.getBannedUser().getUsername();
        d.bannedById = ban.getBannedBy().getId();
        d.bannedByUsername = ban.getBannedBy().getUsername();
        d.createdAt = ban.getCreatedAt();
        return d;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getUsername() { return username; }
    public Long getBannedById() { return bannedById; }
    public String getBannedByUsername() { return bannedByUsername; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
