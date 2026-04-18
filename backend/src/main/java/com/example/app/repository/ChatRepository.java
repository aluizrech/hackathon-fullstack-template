package com.example.app.repository;

import com.example.app.entity.Chat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ChatRepository extends JpaRepository<Chat, Long> {

    Optional<Chat> findByTypeAndRoomId(Chat.Type type, Long roomId);

    @Query("SELECT c FROM Chat c WHERE c.type = 'DM' AND " +
           "EXISTS (SELECT p FROM ChatParticipant p WHERE p.chat = c AND p.user.id = :u1) AND " +
           "EXISTS (SELECT p FROM ChatParticipant p WHERE p.chat = c AND p.user.id = :u2)")
    Optional<Chat> findDmBetween(@Param("u1") Long u1, @Param("u2") Long u2);
}
