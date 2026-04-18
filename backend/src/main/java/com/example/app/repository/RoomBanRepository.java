package com.example.app.repository;

import com.example.app.entity.ChatRoom;
import com.example.app.entity.RoomBan;
import com.example.app.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomBanRepository extends JpaRepository<RoomBan, Long> {

    Optional<RoomBan> findByRoomAndBannedUser(ChatRoom room, User bannedUser);
    boolean existsByRoomAndBannedUser(ChatRoom room, User bannedUser);
    List<RoomBan> findByRoom(ChatRoom room);

    @Transactional
    void deleteByRoomAndBannedUser(ChatRoom room, User bannedUser);

    @Transactional
    void deleteByRoom(ChatRoom room);

    @Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("DELETE FROM RoomBan b WHERE b.bannedUser = :user OR b.bannedBy = :user")
    void deleteAllByUser(@org.springframework.data.repository.query.Param("user") User user);
}
