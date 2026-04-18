package com.example.app.controller;

import com.example.app.dto.*;
import com.example.app.service.RoomService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    @Autowired private RoomService roomService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomDto createRoom(@RequestBody CreateRoomRequest req) {
        return roomService.createRoom(req);
    }

    @GetMapping("/public")
    public List<RoomDto> getPublicRooms(@RequestParam(required = false, defaultValue = "") String search) {
        return roomService.getPublicRooms(search);
    }

    @GetMapping("/my")
    public List<RoomDto> getMyRooms() {
        return roomService.getMyRooms();
    }

    @GetMapping("/invitations/pending")
    public List<RoomInvitationDto> getPendingInvitations() {
        return roomService.getMyPendingInvitations();
    }

    @GetMapping("/{id}")
    public RoomDto getRoom(@PathVariable Long id) {
        return roomService.getRoomDetails(id);
    }

    @PostMapping("/{id}/join")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void joinRoom(@PathVariable Long id) {
        roomService.joinRoom(id);
    }

    @PostMapping("/{id}/leave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leaveRoom(@PathVariable Long id) {
        roomService.leaveRoom(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRoom(@PathVariable Long id) {
        roomService.deleteRoom(id);
    }

    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateRoom(@PathVariable Long id, @RequestBody Map<String, String> body) {
        roomService.updateRoom(id, body.get("name"), body.get("description"), body.get("visibility"));
    }

    @GetMapping("/{id}/members")
    public List<RoomMemberDto> getMembers(@PathVariable Long id) {
        return roomService.getMembers(id);
    }

    @GetMapping("/{id}/banned")
    public List<RoomBanDto> getBanned(@PathVariable Long id) {
        return roomService.getBanned(id);
    }

    @PostMapping("/{id}/members/{userId}/ban")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(@PathVariable Long id, @PathVariable Long userId) {
        roomService.removeMember(id, userId);
    }

    @DeleteMapping("/{id}/bans/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unbanUser(@PathVariable Long id, @PathVariable Long userId) {
        roomService.unbanUser(id, userId);
    }

    @PostMapping("/{id}/admins/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void grantAdmin(@PathVariable Long id, @PathVariable Long userId) {
        roomService.grantAdmin(id, userId);
    }

    @DeleteMapping("/{id}/admins/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeAdmin(@PathVariable Long id, @PathVariable Long userId) {
        roomService.revokeAdmin(id, userId);
    }

    @PostMapping("/{id}/invite")
    @ResponseStatus(HttpStatus.CREATED)
    public RoomInvitationDto inviteUser(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return roomService.inviteUser(id, body.get("username"));
    }

    @PostMapping("/{id}/invite/accept")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void acceptInvitation(@PathVariable Long id) {
        roomService.acceptInvitation(id);
    }

    @PostMapping("/{id}/invite/decline")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void declineInvitation(@PathVariable Long id) {
        roomService.declineInvitation(id);
    }
}
