package com.example.app.dto;

import com.example.app.entity.Chat;

public class ChatDto {
    private Long id;
    private String type;
    private Long roomId;

    public static ChatDto from(Chat c) {
        ChatDto dto = new ChatDto();
        dto.id = c.getId();
        dto.type = c.getType().name();
        dto.roomId = c.getRoomId();
        return dto;
    }

    public Long getId() { return id; }
    public String getType() { return type; }
    public Long getRoomId() { return roomId; }
}
