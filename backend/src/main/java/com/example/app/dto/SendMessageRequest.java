package com.example.app.dto;

public class SendMessageRequest {
    private Long chatId;
    private String content;
    private Long replyToId;
    private String clientId;

    public Long getChatId() { return chatId; }
    public void setChatId(Long chatId) { this.chatId = chatId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Long getReplyToId() { return replyToId; }
    public void setReplyToId(Long replyToId) { this.replyToId = replyToId; }
    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }

    private java.util.List<Long> attachmentIds;
    public java.util.List<Long> getAttachmentIds() { return attachmentIds; }
    public void setAttachmentIds(java.util.List<Long> attachmentIds) { this.attachmentIds = attachmentIds; }
}
