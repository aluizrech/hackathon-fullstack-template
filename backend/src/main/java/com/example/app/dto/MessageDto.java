package com.example.app.dto;

import com.example.app.entity.Message;

import java.time.LocalDateTime;
import java.util.List;

public class MessageDto {
    private Long id;
    private Long chatId;
    private Long senderId;
    private String senderUsername;
    private String content;
    private Long replyToId;
    private ReplyPreview replyToPreview;
    private boolean edited;
    private boolean deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String clientId;
    private List<AttachmentDto> attachments;

    public static MessageDto from(Message m) {
        return from(m, null);
    }

    public static MessageDto from(Message m, Message replyTo) {
        MessageDto dto = new MessageDto();
        dto.id = m.getId();
        dto.chatId = m.getChat().getId();
        dto.senderId = m.getSender().getId();
        dto.senderUsername = m.getSender().getUsername();
        dto.content = m.isDeleted() ? null : m.getContent();
        dto.replyToId = m.getReplyToId();
        dto.edited = m.isEdited();
        dto.deleted = m.isDeleted();
        dto.createdAt = m.getCreatedAt();
        dto.updatedAt = m.getUpdatedAt();
        dto.clientId = m.getClientId();
        if (replyTo != null && !replyTo.isDeleted()) {
            dto.replyToPreview = new ReplyPreview(
                replyTo.getSender().getUsername(),
                replyTo.getContent().length() > 80 ? replyTo.getContent().substring(0, 80) : replyTo.getContent()
            );
        }
        return dto;
    }

    public static class ReplyPreview {
        private String senderUsername;
        private String content;

        public ReplyPreview(String senderUsername, String content) {
            this.senderUsername = senderUsername;
            this.content = content;
        }

        public String getSenderUsername() { return senderUsername; }
        public String getContent() { return content; }
    }

    public Long getId() { return id; }
    public Long getChatId() { return chatId; }
    public Long getSenderId() { return senderId; }
    public String getSenderUsername() { return senderUsername; }
    public String getContent() { return content; }
    public Long getReplyToId() { return replyToId; }
    public ReplyPreview getReplyToPreview() { return replyToPreview; }
    public boolean isEdited() { return edited; }
    public boolean isDeleted() { return deleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public String getClientId() { return clientId; }
    public List<AttachmentDto> getAttachments() { return attachments; }
    public void setAttachments(List<AttachmentDto> attachments) { this.attachments = attachments; }
}
