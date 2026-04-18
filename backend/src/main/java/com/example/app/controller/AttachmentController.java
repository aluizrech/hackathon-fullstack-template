package com.example.app.controller;

import com.example.app.dto.AttachmentDto;
import com.example.app.entity.Attachment;
import com.example.app.service.AttachmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/attachments")
public class AttachmentController {

    @Autowired private AttachmentService attachmentService;

    @PostMapping("/upload")
    public AttachmentDto upload(
            @RequestParam("chatId") Long chatId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "comment", required = false) String comment) {
        return attachmentService.upload(chatId, file, comment);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        Attachment meta = attachmentService.getById(id);
        Resource resource = attachmentService.download(id);

        String contentType = meta.getContentType();
        boolean inline = contentType.startsWith("image/") || contentType.equals("application/pdf");

        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(contentType))
            .header(HttpHeaders.CONTENT_DISPOSITION,
                (inline ? "inline" : "attachment") + "; filename=\"" + meta.getOriginalFileName() + "\"")
            .body(resource);
    }
}
