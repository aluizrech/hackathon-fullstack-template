package com.example.app.repository;

import com.example.app.entity.ChatRoom;
import com.example.app.entity.RoomAdmin;
import com.example.app.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomAdminRepository extends JpaRepository<RoomAdmin, Long> {

    Optional<RoomAdmin> findByRoomAndUser(ChatRoom room, User user);
    boolean existsByRoomAndUser(ChatRoom room, User user);
    List<RoomAdmin> findByRoom(ChatRoom room);

    @Transactional
    void deleteByRoomAndUser(ChatRoom room, User user);

    @Transactional
    void deleteByRoom(ChatRoom room);

    @Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("DELETE FROM RoomAdmin a WHERE a.user = :user")
    void deleteAllByUser(@org.springframework.data.repository.query.Param("user") User user);
}
