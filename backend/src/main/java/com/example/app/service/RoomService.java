package com.example.app.service;

import com.example.app.dto.*;
import com.example.app.entity.*;
import com.example.app.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RoomService {

    @Autowired private ChatRoomRepository roomRepo;
    @Autowired private RoomMemberRepository memberRepo;
    @Autowired private RoomAdminRepository adminRepo;
    @Autowired private RoomBanRepository banRepo;
    @Autowired private RoomInvitationRepository invitationRepo;
    @Autowired private UserRepository userRepo;
    @Autowired private SessionService sessionService;
    @Autowired private SimpMessagingTemplate ws;

    private User me() {
        return (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    @Transactional
    public RoomDto createRoom(CreateRoomRequest req) {
        User owner = me();
        String name = req.getName() == null ? "" : req.getName().trim();
        if (name.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Room name is required");
        if (roomRepo.existsByName(name))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Room name already taken");

        ChatRoom.Visibility vis;
        try { vis = ChatRoom.Visibility.valueOf(req.getVisibility().toUpperCase()); }
        catch (Exception e) { vis = ChatRoom.Visibility.PUBLIC; }

        ChatRoom room = new ChatRoom();
        room.setName(name);
        room.setDescription(req.getDescription() != null ? req.getDescription().trim() : "");
        room.setVisibility(vis);
        room.setOwner(owner);
        room = roomRepo.save(room);

        addMember(room, owner);
        addAdmin(room, owner);

        return toDto(room, owner, true, true);
    }

    public List<RoomDto> getPublicRooms(String search) {
        User me = me();
        return roomRepo.findByVisibilityAndSearch(ChatRoom.Visibility.PUBLIC, search == null ? "" : search)
            .stream()
            .map(r -> toDto(r, me,
                memberRepo.existsByRoomAndUser(r, me),
                adminRepo.existsByRoomAndUser(r, me)))
            .collect(Collectors.toList());
    }

    public List<RoomDto> getMyRooms() {
        User me = me();
        return memberRepo.findByUser(me).stream()
            .map(m -> {
                ChatRoom r = m.getRoom();
                return toDto(r, me, true, adminRepo.existsByRoomAndUser(r, me));
            })
            .collect(Collectors.toList());
    }

    public RoomDto getRoomDetails(Long roomId) {
        User me = me();
        ChatRoom room = getRoom(roomId);
        boolean isMember = memberRepo.existsByRoomAndUser(room, me);
        if (room.getVisibility() == ChatRoom.Visibility.PRIVATE && !isMember)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a member of this room");
        return toDto(room, me, isMember, adminRepo.existsByRoomAndUser(room, me));
    }

    @Transactional
    public void joinRoom(Long roomId) {
        User me = me();
        ChatRoom room = getRoom(roomId);

        if (room.getVisibility() == ChatRoom.Visibility.PRIVATE)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Private room — join via invitation");
        if (banRepo.existsByRoomAndBannedUser(room, me))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are banned from this room");
        if (memberRepo.existsByRoomAndUser(room, me))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already a member");

        addMember(room, me);
        notifyRoom(roomId, "MEMBER_JOINED", Map.of("userId", me.getId(), "username", me.getUsername(), "roomId", roomId));
    }

    @Transactional
    public void leaveRoom(Long roomId) {
        User me = me();
        ChatRoom room = getRoom(roomId);

        if (room.getOwner().getId().equals(me.getId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Owner cannot leave. Delete the room instead.");
        if (!memberRepo.existsByRoomAndUser(room, me))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Not a member");

        memberRepo.deleteByRoomAndUser(room, me);
        adminRepo.deleteByRoomAndUser(room, me);
        notifyRoom(roomId, "MEMBER_LEFT", Map.of("userId", me.getId(), "username", me.getUsername(), "roomId", roomId));
    }

    @Transactional
    public void deleteRoom(Long roomId) {
        User me = me();
        ChatRoom room = getRoom(roomId);
        if (!room.getOwner().getId().equals(me.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner can delete the room");

        invitationRepo.deleteByRoom(room);
        banRepo.deleteByRoom(room);
        adminRepo.deleteByRoom(room);
        memberRepo.deleteByRoom(room);
        roomRepo.delete(room);
    }

    @Transactional
    public RoomInvitationDto inviteUser(Long roomId, String username) {
        User me = me();
        ChatRoom room = getRoom(roomId);

        if (!memberRepo.existsByRoomAndUser(room, me))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a member of this room");

        User target = userRepo.findByUsername(username)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (banRepo.existsByRoomAndBannedUser(room, target))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User is banned from this room");
        if (memberRepo.existsByRoomAndUser(room, target))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User is already a member");

        // Reuse existing invitation or create new
        RoomInvitation inv = invitationRepo.findByRoomAndInvitee(room, target).orElse(null);
        if (inv != null) {
            if (inv.getStatus() == RoomInvitation.Status.PENDING)
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Invitation already pending");
            inv.setStatus(RoomInvitation.Status.PENDING);
            inv.setInvitedBy(me);
        } else {
            inv = new RoomInvitation();
            inv.setRoom(room);
            inv.setInvitee(target);
            inv.setInvitedBy(me);
        }
        inv = invitationRepo.save(inv);

        Map<String, Object> event = Map.of("type", "ROOM_INVITATION", "data", RoomInvitationDto.from(inv));
        ws.convertAndSendToUser(target.getUsername(), "/queue/notifications", event);
        ws.convertAndSendToUser(target.getUsername(), "/queue/room-invitations", event);

        return RoomInvitationDto.from(inv);
    }

    @Transactional
    public void acceptInvitation(Long roomId) {
        User me = me();
        ChatRoom room = getRoom(roomId);

        RoomInvitation inv = invitationRepo.findByRoomAndInviteeAndStatus(room, me, RoomInvitation.Status.PENDING)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No pending invitation"));

        if (banRepo.existsByRoomAndBannedUser(room, me))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are banned from this room");

        inv.setStatus(RoomInvitation.Status.ACCEPTED);
        invitationRepo.save(inv);
        addMember(room, me);
        notifyRoom(roomId, "MEMBER_JOINED", Map.of("userId", me.getId(), "username", me.getUsername(), "roomId", roomId));
    }

    @Transactional
    public void declineInvitation(Long roomId) {
        User me = me();
        ChatRoom room = getRoom(roomId);
        RoomInvitation inv = invitationRepo.findByRoomAndInviteeAndStatus(room, me, RoomInvitation.Status.PENDING)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No pending invitation"));
        inv.setStatus(RoomInvitation.Status.DECLINED);
        invitationRepo.save(inv);
    }

    @Transactional
    public void removeMember(Long roomId, Long userId) {
        User me = me();
        ChatRoom room = getRoom(roomId);
        requireAdmin(room, me);

        User target = userRepo.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (room.getOwner().getId().equals(userId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot ban the owner");

        if (adminRepo.existsByRoomAndUser(room, target) && !room.getOwner().getId().equals(me.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner can remove an admin");

        memberRepo.deleteByRoomAndUser(room, target);
        adminRepo.deleteByRoomAndUser(room, target);

        if (!banRepo.existsByRoomAndBannedUser(room, target)) {
            RoomBan ban = new RoomBan();
            ban.setRoom(room);
            ban.setBannedUser(target);
            ban.setBannedBy(me);
            banRepo.save(ban);
        }
        notifyRoom(roomId, "MEMBER_BANNED", Map.of("userId", userId, "username", target.getUsername(), "roomId", roomId));
    }

    @Transactional
    public void unbanUser(Long roomId, Long userId) {
        User me = me();
        ChatRoom room = getRoom(roomId);
        requireAdmin(room, me);

        User target = userRepo.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        banRepo.deleteByRoomAndBannedUser(room, target);
        notifyRoom(roomId, "MEMBER_UNBANNED", Map.of("userId", userId, "username", target.getUsername(), "roomId", roomId));
    }

    @Transactional
    public void grantAdmin(Long roomId, Long userId) {
        User me = me();
        ChatRoom room = getRoom(roomId);
        requireAdmin(room, me);

        User target = userRepo.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (!memberRepo.existsByRoomAndUser(room, target))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User is not a member");

        addAdmin(room, target);
        notifyRoom(roomId, "ADMIN_GRANTED", Map.of("userId", userId, "username", target.getUsername(), "roomId", roomId));
    }

    @Transactional
    public void revokeAdmin(Long roomId, Long userId) {
        User me = me();
        ChatRoom room = getRoom(roomId);
        requireAdmin(room, me);

        if (room.getOwner().getId().equals(userId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot revoke the owner's admin role");

        User target = userRepo.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        adminRepo.deleteByRoomAndUser(room, target);
        notifyRoom(roomId, "ADMIN_REVOKED", Map.of("userId", userId, "username", target.getUsername(), "roomId", roomId));
    }

    public List<RoomMemberDto> getMembers(Long roomId) {
        User me = me();
        ChatRoom room = getRoom(roomId);
        if (!memberRepo.existsByRoomAndUser(room, me))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a member");

        return memberRepo.findByRoom(room).stream().map(m -> {
            RoomMemberDto dto = new RoomMemberDto();
            dto.setUserId(m.getUser().getId());
            dto.setUsername(m.getUser().getUsername());
            String role = room.getOwner().getId().equals(m.getUser().getId()) ? "owner"
                : adminRepo.existsByRoomAndUser(room, m.getUser()) ? "admin" : "member";
            dto.setRole(role);
            dto.setPresenceStatus(sessionService.getUserPresence(m.getUser().getId()).name());
            return dto;
        }).collect(Collectors.toList());
    }

    public List<RoomBanDto> getBanned(Long roomId) {
        User me = me();
        ChatRoom room = getRoom(roomId);
        requireAdmin(room, me);
        return banRepo.findByRoom(room).stream().map(RoomBanDto::from).collect(Collectors.toList());
    }

    public List<RoomInvitationDto> getMyPendingInvitations() {
        User me = me();
        return invitationRepo.findByInviteeAndStatus(me, RoomInvitation.Status.PENDING)
            .stream().map(RoomInvitationDto::from).collect(Collectors.toList());
    }

    @Transactional
    public void updateRoom(Long roomId, String name, String description, String visibility) {
        User me = me();
        ChatRoom room = getRoom(roomId);
        if (!room.getOwner().getId().equals(me.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner can update room settings");

        if (name != null && !name.trim().isEmpty()) {
            String newName = name.trim();
            if (!newName.equals(room.getName()) && roomRepo.existsByName(newName))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Room name already taken");
            room.setName(newName);
        }
        if (description != null) room.setDescription(description.trim());
        if (visibility != null) {
            try { room.setVisibility(ChatRoom.Visibility.valueOf(visibility.toUpperCase())); }
            catch (Exception ignored) {}
        }
        roomRepo.save(room);
    }

    // --- helpers ---

    private ChatRoom getRoom(Long roomId) {
        return roomRepo.findById(roomId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));
    }

    private void requireAdmin(ChatRoom room, User user) {
        if (!adminRepo.existsByRoomAndUser(room, user))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
    }

    private void addMember(ChatRoom room, User user) {
        if (!memberRepo.existsByRoomAndUser(room, user)) {
            RoomMember m = new RoomMember();
            m.setRoom(room);
            m.setUser(user);
            memberRepo.save(m);
        }
    }

    private void addAdmin(ChatRoom room, User user) {
        if (!adminRepo.existsByRoomAndUser(room, user)) {
            RoomAdmin a = new RoomAdmin();
            a.setRoom(room);
            a.setUser(user);
            adminRepo.save(a);
        }
    }

    private RoomDto toDto(ChatRoom room, User me, boolean isMember, boolean isAdmin) {
        RoomDto dto = new RoomDto();
        dto.setId(room.getId());
        dto.setName(room.getName());
        dto.setDescription(room.getDescription());
        dto.setVisibility(room.getVisibility().name());
        dto.setOwnerId(room.getOwner().getId());
        dto.setOwnerUsername(room.getOwner().getUsername());
        dto.setMemberCount(memberRepo.countByRoom(room));
        dto.setMember(isMember);
        dto.setAdmin(isAdmin || room.getOwner().getId().equals(me.getId()));
        dto.setCreatedAt(room.getCreatedAt());
        return dto;
    }

    private void notifyRoom(Long roomId, String type, Object data) {
        try { ws.convertAndSend("/topic/room." + roomId, Map.of("type", type, "data", data)); }
        catch (Exception ignored) {}
    }
}
