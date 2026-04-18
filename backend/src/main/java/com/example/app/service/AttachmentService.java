package com.example.app.service;

import com.example.app.dto.AttachmentDto;
import com.example.app.entity.Attachment;
import com.example.app.entity.User;
import com.example.app.repository.AttachmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AttachmentService {

    private static final long MAX_IMAGE_SIZE = 3L * 1024 * 1024;   // 3 MB
    private static final long MAX_FILE_SIZE  = 20L * 1024 * 1024;  // 20 MB

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir;

    @Autowired private AttachmentRepository attachmentRepo;
    @Autowired private ChatService chatService;

    private User me() {
        return (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    @Transactional
    public AttachmentDto upload(Long chatId, MultipartFile file, String comment) {
        User me = me();
        chatService.assertAccessByChatId(chatId, me);

        String contentType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();
        boolean isImage = contentType.startsWith("image/");
        long maxSize = isImage ? MAX_IMAGE_SIZE : MAX_FILE_SIZE;

        if (file.getSize() > maxSize)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "File too large (max " + (maxSize / 1024 / 1024) + " MB for " + (isImage ? "images" : "files") + ")");

        String ext = "";
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        int dot = original.lastIndexOf('.');
        if (dot >= 0) ext = original.substring(dot);

        String stored = UUID.randomUUID() + ext;

        try {
            Path dir = Paths.get(uploadDir);
            Files.createDirectories(dir);
            Files.copy(file.getInputStream(), dir.resolve(stored), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store file");
        }

        Attachment a = new Attachment();
        a.setChatId(chatId);
        a.setUploader(me);
        a.setOriginalFileName(original);
        a.setStoredFileName(stored);
        a.setContentType(contentType);
        a.setSize(file.getSize());
        a.setComment(comment);
        return AttachmentDto.from(attachmentRepo.save(a));
    }

    public Resource download(Long attachmentId) {
        User me = me();
        Attachment a = attachmentRepo.findById(attachmentId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Attachment not found"));

        chatService.assertAccessByChatId(a.getChatId(), me);

        try {
            Path file = Paths.get(uploadDir).resolve(a.getStoredFileName());
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists())
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found on disk");
            return resource;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read file");
        }
    }

    public Attachment getById(Long id) {
        return attachmentRepo.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Attachment not found"));
    }

    public Map<Long, List<AttachmentDto>> getForMessages(Collection<Long> messageIds) {
        return attachmentRepo.findByMessageIdIn(messageIds).stream()
            .collect(Collectors.groupingBy(
                Attachment::getMessageId,
                Collectors.mapping(AttachmentDto::from, Collectors.toList())
            ));
    }
}
