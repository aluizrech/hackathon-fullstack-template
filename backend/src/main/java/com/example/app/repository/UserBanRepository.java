package com.example.app.repository;

import com.example.app.entity.User;
import com.example.app.entity.UserBan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserBanRepository extends JpaRepository<UserBan, Long> {

    Optional<UserBan> findByBannerAndBanned(User banner, User banned);

    List<UserBan> findByBanner(User banner);

    @Query("SELECT COUNT(b) > 0 FROM UserBan b WHERE (b.banner = :a AND b.banned = :b) OR (b.banner = :b AND b.banned = :a)")
    boolean existsBanBetween(@Param("a") User a, @Param("b") User b);

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @Query("DELETE FROM UserBan b WHERE b.banner = :user OR b.banned = :user")
    void deleteAllByUser(@Param("user") User user);
}
