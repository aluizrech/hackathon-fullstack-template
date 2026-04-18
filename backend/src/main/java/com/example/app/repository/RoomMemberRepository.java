package com.example.app.repository;

import com.example.app.entity.ChatRoom;
import com.example.app.entity.RoomMember;
import com.example.app.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomMemberRepository extends JpaRepository<RoomMember, Long> {

    Optional<RoomMember> findByRoomAndUser(ChatRoom room, User user);
    boolean existsByRoomAndUser(ChatRoom room, User user);
    List<RoomMember> findByRoom(ChatRoom room);
    List<RoomMember> findByUser(User user);
    int countByRoom(ChatRoom room);

    @Transactional
    void deleteByRoomAndUser(ChatRoom room, User user);

    @Transactional
    void deleteByRoom(ChatRoom room);

    int countByUser(User user);

    @Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("DELETE FROM RoomMember m WHERE m.user = :user")
    void deleteAllByUser(@org.springframework.data.repository.query.Param("user") User user);
}
