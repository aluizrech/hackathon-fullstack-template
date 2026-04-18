package com.example.app.dto;

import com.example.app.entity.FriendRequest;
import java.time.LocalDateTime;

public class FriendRequestDto {
    private Long id;
    private Long senderId;
    private String senderUsername;
    private Long receiverId;
    private String receiverUsername;
    private String message;
    private String status;
    private LocalDateTime createdAt;

    public static FriendRequestDto from(FriendRequest r) {
        FriendRequestDto d = new FriendRequestDto();
        d.id = r.getId();
        d.senderId = r.getSender().getId();
        d.senderUsername = r.getSender().getUsername();
        d.receiverId = r.getReceiver().getId();
        d.receiverUsername = r.getReceiver().getUsername();
        d.message = r.getMessage();
        d.status = r.getStatus().name();
        d.createdAt = r.getCreatedAt();
        return d;
    }

    public Long getId() { return id; }
    public Long getSenderId() { return senderId; }
    public String getSenderUsername() { return senderUsername; }
    public Long getReceiverId() { return receiverId; }
    public String getReceiverUsername() { return receiverUsername; }
    public String getMessage() { return message; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
