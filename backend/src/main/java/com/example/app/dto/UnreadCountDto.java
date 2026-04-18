package com.example.app.dto;

public class UnreadCountDto {
    private Long chatId;
    private long unreadCount;
    private Long friendUserId;

    public UnreadCountDto(Long chatId, long unreadCount) {
        this.chatId = chatId;
        this.unreadCount = unreadCount;
    }

    public UnreadCountDto(Long chatId, long unreadCount, Long friendUserId) {
        this.chatId = chatId;
        this.unreadCount = unreadCount;
        this.friendUserId = friendUserId;
    }

    public Long getChatId() { return chatId; }
    public long getUnreadCount() { return unreadCount; }
    public Long getFriendUserId() { return friendUserId; }
}
