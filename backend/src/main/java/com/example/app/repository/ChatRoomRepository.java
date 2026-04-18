package com.example.app.repository;

import com.example.app.entity.ChatRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatRoomRepository extends JpaRepository<ChatRoom, Long> {

    boolean existsByName(String name);

    List<ChatRoom> findByOwner(com.example.app.entity.User owner);

    @Query("SELECT r FROM ChatRoom r WHERE r.visibility = :visibility AND " +
           "(:search = '' OR LOWER(r.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(r.description) LIKE LOWER(CONCAT('%', :search, '%')))")
    List<ChatRoom> findByVisibilityAndSearch(
            @Param("visibility") ChatRoom.Visibility visibility,
            @Param("search") String search);
}
