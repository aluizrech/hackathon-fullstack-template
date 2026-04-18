package com.example.app.dto;

import com.example.app.entity.Attachment;

public class AttachmentDto {
    private Long id;
    private String originalFileName;
    private String contentType;
    private long size;
    private String comment;

    public static AttachmentDto from(Attachment a) {
        AttachmentDto dto = new AttachmentDto();
        dto.id = a.getId();
        dto.originalFileName = a.getOriginalFileName();
        dto.contentType = a.getContentType();
        dto.size = a.getSize();
        dto.comment = a.getComment();
        return dto;
    }

    public Long getId() { return id; }
    public String getOriginalFileName() { return originalFileName; }
    public String getContentType() { return contentType; }
    public long getSize() { return size; }
    public String getComment() { return comment; }
}
