package com.example.app.dto;

import com.example.app.entity.RoomInvitation;
import java.time.LocalDateTime;

public class RoomInvitationDto {
    private Long id;
    private Long roomId;
    private String roomName;
    private Long inviteeId;
    private String inviteeUsername;
    private Long invitedById;
    private String invitedByUsername;
    private String status;
    private LocalDateTime createdAt;

    public static RoomInvitationDto from(RoomInvitation inv) {
        RoomInvitationDto d = new RoomInvitationDto();
        d.id = inv.getId();
        d.roomId = inv.getRoom().getId();
        d.roomName = inv.getRoom().getName();
        d.inviteeId = inv.getInvitee().getId();
        d.inviteeUsername = inv.getInvitee().getUsername();
        d.invitedById = inv.getInvitedBy().getId();
        d.invitedByUsername = inv.getInvitedBy().getUsername();
        d.status = inv.getStatus().name();
        d.createdAt = inv.getCreatedAt();
        return d;
    }

    public Long getId() { return id; }
    public Long getRoomId() { return roomId; }
    public String getRoomName() { return roomName; }
    public Long getInviteeId() { return inviteeId; }
    public String getInviteeUsername() { return inviteeUsername; }
    public Long getInvitedById() { return invitedById; }
    public String getInvitedByUsername() { return invitedByUsername; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
