package com.example.app.repository;

import com.example.app.entity.FriendRequest;
import com.example.app.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FriendRequestRepository extends JpaRepository<FriendRequest, Long> {

    Optional<FriendRequest> findBySenderAndReceiver(User sender, User receiver);

    @Query("SELECT r FROM FriendRequest r WHERE r.sender = :sender AND r.receiver = :receiver AND r.status = 'PENDING'")
    Optional<FriendRequest> findPendingBySenderAndReceiver(@Param("sender") User sender, @Param("receiver") User receiver);

    @Query("SELECT r FROM FriendRequest r WHERE (r.sender = :user OR r.receiver = :user) AND r.status = 'PENDING'")
    List<FriendRequest> findPendingByUser(@Param("user") User user);

    @Query("SELECT r FROM FriendRequest r WHERE (r.sender = :a AND r.receiver = :b) OR (r.sender = :b AND r.receiver = :a)")
    Optional<FriendRequest> findBetweenUsers(@Param("a") User a, @Param("b") User b);

    @Query("SELECT r FROM FriendRequest r WHERE (r.sender = :a AND r.receiver = :b) OR (r.sender = :b AND r.receiver = :a)")
    List<FriendRequest> findAllBetweenUsers(@Param("a") User a, @Param("b") User b);

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @Query("DELETE FROM FriendRequest r WHERE r.sender = :user OR r.receiver = :user")
    void deleteAllByUser(@Param("user") User user);
}
