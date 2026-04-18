package com.example.app.repository;

import com.example.app.entity.ChatRoom;
import com.example.app.entity.RoomInvitation;
import com.example.app.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomInvitationRepository extends JpaRepository<RoomInvitation, Long> {

    Optional<RoomInvitation> findByRoomAndInvitee(ChatRoom room, User invitee);
    Optional<RoomInvitation> findByRoomAndInviteeAndStatus(ChatRoom room, User invitee, RoomInvitation.Status status);
    List<RoomInvitation> findByInviteeAndStatus(User invitee, RoomInvitation.Status status);
    boolean existsByRoomAndInvitee(ChatRoom room, User invitee);

    @Transactional
    void deleteByRoom(ChatRoom room);

    @Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("DELETE FROM RoomInvitation i WHERE i.invitee = :user OR i.invitedBy = :user")
    void deleteAllByUser(@org.springframework.data.repository.query.Param("user") User user);
}
