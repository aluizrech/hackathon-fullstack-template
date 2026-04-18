package com.example.app.repository;

import com.example.app.entity.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
    List<Attachment> findByMessageIdIn(Collection<Long> messageIds);
    List<Attachment> findByMessageId(Long messageId);
    List<Attachment> findByUploaderId(Long uploaderId);

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("DELETE FROM Attachment a WHERE a.uploader.id = :uploaderId")
    void deleteByUploaderId(@org.springframework.data.repository.query.Param("uploaderId") Long uploaderId);

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("DELETE FROM Attachment a WHERE a.messageId IN :messageIds")
    void deleteByMessageIdIn(@org.springframework.data.repository.query.Param("messageIds") java.util.List<Long> messageIds);
}
