package com.example.app.repository;

import com.example.app.entity.Friendship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FriendshipRepository extends JpaRepository<Friendship, Long> {

    // user1.id < user2.id is always enforced, so one direction is sufficient
    Optional<Friendship> findByUser1IdAndUser2Id(Long user1Id, Long user2Id);

    @Query("SELECT f FROM Friendship f WHERE f.user1.id = :uid OR f.user2.id = :uid")
    List<Friendship> findAllByUserId(@Param("uid") Long userId);

    @Query("SELECT COUNT(f) > 0 FROM Friendship f WHERE (f.user1.id = :a AND f.user2.id = :b) OR (f.user1.id = :b AND f.user2.id = :a)")
    boolean existsBetween(@Param("a") Long aId, @Param("b") Long bId);

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @Query("DELETE FROM Friendship f WHERE f.user1.id = :uid OR f.user2.id = :uid")
    void deleteAllByUserId(@Param("uid") Long userId);

    @Query("SELECT COUNT(f) FROM Friendship f WHERE f.user1.id = :uid OR f.user2.id = :uid")
    long countByUserId(@Param("uid") Long userId);
}
