package com.example.app.repository;

import com.example.app.entity.AuthToken;
import com.example.app.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AuthTokenRepository extends JpaRepository<AuthToken, Long> {
    Optional<AuthToken> findByToken(String token);

    List<AuthToken> findByUserAndExpiresAtAfter(User user, LocalDateTime now);

    List<AuthToken> findByUserIdAndExpiresAtAfter(Long userId, LocalDateTime now);

    Optional<AuthToken> findByIdAndUser(Long id, User user);

    @Transactional
    void deleteByToken(String token);

    @Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("DELETE FROM AuthToken t WHERE t.user = :user")
    void deleteAllByUser(@org.springframework.data.repository.query.Param("user") User user);

    @org.springframework.data.jpa.repository.Query("SELECT MAX(t.lastActivityAt) FROM AuthToken t WHERE t.user = :user AND t.expiresAt > :now")
    java.util.Optional<java.time.LocalDateTime> findLastActivityByUser(
        @org.springframework.data.repository.query.Param("user") User user,
        @org.springframework.data.repository.query.Param("now") java.time.LocalDateTime now);
}
