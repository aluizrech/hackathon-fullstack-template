package com.example.app.service;

import com.example.app.dto.UserProfileDto;
import com.example.app.entity.*;
import com.example.app.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserService {

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir;

    @Autowired private UserRepository userRepo;
    @Autowired private AuthTokenRepository authTokenRepo;
    @Autowired private MessageRepository messageRepo;
    @Autowired private AttachmentRepository attachmentRepo;
    @Autowired private FriendshipRepository friendshipRepo;
    @Autowired private FriendRequestRepository friendRequestRepo;
    @Autowired private UserBanRepository userBanRepo;
    @Autowired private RoomMemberRepository roomMemberRepo;
    @Autowired private RoomAdminRepository roomAdminRepo;
    @Autowired private RoomBanRepository roomBanRepo;
    @Autowired private RoomInvitationRepository invitationRepo;
    @Autowired private ChatRoomRepository chatRoomRepo;
    @Autowired private ChatRepository chatRepo;
    @Autowired private ChatParticipantRepository participantRepo;
    @Autowired private PasswordEncoder passwordEncoder;

    private User me() {
        return (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    public UserProfileDto getProfile() {
        User me = me();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime lastActivity = authTokenRepo.findLastActivityByUser(me, now).orElse(me.getCreatedAt());
        long activeSessions = authTokenRepo.findByUserAndExpiresAtAfter(me, now).size();
        long roomsCount = roomMemberRepo.countByUser(me);
        long messagesCount = messageRepo.countBySenderIdAndDeletedFalse(me.getId());
        long friendsCount = friendshipRepo.countByUserId(me.getId());

        return new UserProfileDto(me.getId(), me.getUsername(), me.getEmail(), me.getCreatedAt(),
                lastActivity, activeSessions, roomsCount, messagesCount, friendsCount);
    }

    @Transactional
    public void changePassword(String currentPassword, String newPassword) {
        User me = me();
        if (currentPassword == null || !passwordEncoder.matches(currentPassword, me.getPasswordHash()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        if (newPassword == null || newPassword.length() < 6)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must be at least 6 characters");
        me.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepo.save(me);
    }

    @Transactional
    public void deleteAccount(String password) {
        User me = me();
        if (password == null || !passwordEncoder.matches(password, me.getPasswordHash()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Password is incorrect");

        // 1. Delete all files uploaded by user
        attachmentRepo.findByUploaderId(me.getId()).forEach(a -> {
            try { Files.deleteIfExists(Paths.get(uploadDir, a.getStoredFileName())); } catch (IOException ignored) {}
        });
        attachmentRepo.deleteByUploaderId(me.getId());

        // 2. Delete all messages sent by user (clears sender_id FK)
        messageRepo.deleteAllBySenderId(me.getId());

        // 3. Fully delete owned rooms and their chats
        chatRoomRepo.findByOwner(me).forEach(this::deleteRoomFully);

        // 4. Delete DM chats where user participates
        participantRepo.findByUser(me).stream()
                .map(ChatParticipant::getChat)
                .filter(c -> c.getType() == Chat.Type.DM)
                .forEach(this::deleteChatFully);

        // 5. Remove remaining room membership / admin / ban records
        roomAdminRepo.deleteAllByUser(me);
        roomMemberRepo.deleteAllByUser(me);
        roomBanRepo.deleteAllByUser(me);
        invitationRepo.deleteAllByUser(me);

        // 6. Social cleanup
        friendRequestRepo.deleteAllByUser(me);
        friendshipRepo.deleteAllByUserId(me.getId());
        userBanRepo.deleteAllByUser(me);

        // 7. Chat participants (any non-DM chats remaining)
        participantRepo.deleteAllByUser(me);

        // 8. Auth tokens — clear SecurityContext first to avoid stale principal
        authTokenRepo.deleteAllByUser(me);
        SecurityContextHolder.clearContext();

        // 9. Delete user
        userRepo.delete(me);
    }

    private void deleteRoomFully(ChatRoom room) {
        chatRepo.findByTypeAndRoomId(Chat.Type.ROOM, room.getId()).ifPresent(this::deleteChatFully);
        invitationRepo.deleteByRoom(room);
        roomBanRepo.deleteByRoom(room);
        roomAdminRepo.deleteByRoom(room);
        roomMemberRepo.deleteByRoom(room);
        chatRoomRepo.delete(room);
    }

    private void deleteChatFully(Chat chat) {
        List<Long> msgIds = messageRepo.findAllIdsByChat(chat);
        if (!msgIds.isEmpty()) {
            attachmentRepo.findByMessageIdIn(msgIds).forEach(a -> {
                try { Files.deleteIfExists(Paths.get(uploadDir, a.getStoredFileName())); } catch (IOException ignored) {}
            });
            attachmentRepo.deleteByMessageIdIn(msgIds);
        }
        messageRepo.deleteByChat(chat);
        participantRepo.deleteByChat(chat);
        chatRepo.delete(chat);
    }
}
