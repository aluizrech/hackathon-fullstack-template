package com.example.app.dto;

import com.example.app.entity.Friendship;
import com.example.app.entity.User;
import java.time.LocalDateTime;

public class FriendDto {
    private Long friendshipId;
    private Long userId;
    private String username;
    private LocalDateTime friendsSince;
    private String presenceStatus;

    public static FriendDto from(Friendship f, User currentUser) {
        FriendDto d = new FriendDto();
        d.friendshipId = f.getId();
        User friend = f.getUser1().getId().equals(currentUser.getId()) ? f.getUser2() : f.getUser1();
        d.userId = friend.getId();
        d.username = friend.getUsername();
        d.friendsSince = f.getCreatedAt();
        return d;
    }

    public Long getFriendshipId() { return friendshipId; }
    public Long getUserId() { return userId; }
    public String getUsername() { return username; }
    public LocalDateTime getFriendsSince() { return friendsSince; }
    public String getPresenceStatus() { return presenceStatus; }
    public void setPresenceStatus(String presenceStatus) { this.presenceStatus = presenceStatus; }
}
