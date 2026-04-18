package com.example.app.controller;

import com.example.app.dto.*;
import com.example.app.service.FriendService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/friends")
public class FriendController {

    private final FriendService friendService;

    public FriendController(FriendService friendService) {
        this.friendService = friendService;
    }

    @PostMapping("/request")
    @ResponseStatus(HttpStatus.CREATED)
    public FriendRequestDto sendRequest(@RequestBody SendFriendRequestRequest req) {
        return friendService.sendRequest(req.getUsername(), req.getMessage());
    }

    @PostMapping("/request/{id}/accept")
    public FriendRequestDto acceptRequest(@PathVariable Long id) {
        return friendService.acceptRequest(id);
    }

    @PostMapping("/request/{id}/reject")
    public FriendRequestDto rejectRequest(@PathVariable Long id) {
        return friendService.rejectRequest(id);
    }

    @GetMapping
    public List<FriendDto> listFriends() {
        return friendService.listFriends();
    }

    @GetMapping("/requests")
    public List<FriendRequestDto> listRequests() {
        return friendService.listRequests();
    }

    @DeleteMapping("/request/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelRequest(@PathVariable Long id) {
        friendService.cancelRequest(id);
    }

    @DeleteMapping("/{friendshipId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFriend(@PathVariable Long friendshipId) {
        friendService.removeFriend(friendshipId);
    }

    @PostMapping("/ban")
    @ResponseStatus(HttpStatus.CREATED)
    public UserBanDto banUser(@RequestBody Map<String, Long> body) {
        return friendService.banUser(body.get("userId"));
    }

    @DeleteMapping("/ban/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unbanUser(@PathVariable Long userId) {
        friendService.unbanUser(userId);
    }

    @GetMapping("/ban")
    public List<UserBanDto> listBans() {
        return friendService.listBans();
    }

    @GetMapping("/can-message/{userId}")
    public Map<String, Boolean> canMessage(@PathVariable Long userId) {
        return Map.of("canMessage", friendService.canMessage(userId));
    }
}
