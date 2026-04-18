package com.example.app.repository;

import com.example.app.entity.Chat;
import com.example.app.entity.ChatParticipant;
import com.example.app.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChatParticipantRepository extends JpaRepository<ChatParticipant, Long> {
    Optional<ChatParticipant> findByChatAndUser(Chat chat, User user);
    boolean existsByChatAndUser(Chat chat, User user);
    List<ChatParticipant> findByChat(Chat chat);

    @Query("SELECT p FROM ChatParticipant p JOIN FETCH p.chat WHERE p.user = :user")
    List<ChatParticipant> findByUserWithChat(@Param("user") User user);

    List<ChatParticipant> findByUser(User user);

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @Query("DELETE FROM ChatParticipant p WHERE p.user = :user")
    void deleteAllByUser(@Param("user") User user);

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @Query("DELETE FROM ChatParticipant p WHERE p.chat = :chat")
    void deleteByChat(@Param("chat") Chat chat);
}
