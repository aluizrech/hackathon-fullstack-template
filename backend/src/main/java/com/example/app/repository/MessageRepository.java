package com.example.app.repository;

import com.example.app.entity.Chat;
import com.example.app.entity.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<Message, Long> {

    List<Message> findByChatAndDeletedFalseOrderByIdDesc(Chat chat, Pageable pageable);

    List<Message> findByChatAndIdLessThanAndDeletedFalseOrderByIdDesc(Chat chat, Long beforeId, Pageable pageable);

    Optional<Message> findFirstByChatOrderByIdDesc(Chat chat);

    long countByChatAndIdGreaterThanAndDeletedFalse(Chat chat, Long id);

    long countBySenderIdAndDeletedFalse(Long senderId);

    @org.springframework.data.jpa.repository.Query("SELECT m.id FROM Message m WHERE m.chat = :chat")
    java.util.List<Long> findAllIdsByChat(@org.springframework.data.repository.query.Param("chat") Chat chat);

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("DELETE FROM Message m WHERE m.sender.id = :senderId")
    void deleteAllBySenderId(@org.springframework.data.repository.query.Param("senderId") Long senderId);

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("DELETE FROM Message m WHERE m.chat = :chat")
    void deleteByChat(@org.springframework.data.repository.query.Param("chat") Chat chat);
}
