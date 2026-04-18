package com.example.app.service;

import com.example.app.dto.ChatDto;
import com.example.app.entity.*;
import com.example.app.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ChatService {

    @Autowired private ChatRepository chatRepo;
    @Autowired private ChatParticipantRepository participantRepo;
    @Autowired private RoomMemberRepository roomMemberRepo;
    @Autowired private ChatRoomRepository roomRepo;
    @Autowired private FriendshipRepository friendshipRepo;
    @Autowired private UserBanRepository banRepo;
    @Autowired private UserRepository userRepo;

    private User me() {
        return (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    @Transactional
    public ChatDto getOrCreateRoomChat(Long roomId) {
        User me = me();
        ChatRoom room = roomRepo.findById(roomId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));
        if (!roomMemberRepo.existsByRoomAndUser(room, me))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a member of this room");

        Chat chat = chatRepo.findByTypeAndRoomId(Chat.Type.ROOM, roomId)
            .orElseGet(() -> {
                Chat c = new Chat();
                c.setType(Chat.Type.ROOM);
                c.setRoomId(roomId);
                return chatRepo.save(c);
            });
        return ChatDto.from(chat);
    }

    @Transactional
    public ChatDto getOrCreateDmChat(Long otherUserId) {
        User me = me();
        User other = userRepo.findById(otherUserId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (!friendshipRepo.existsBetween(me.getId(), other.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not friends with this user");

        if (banRepo.existsBanBetween(me, other))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Messaging is blocked");

        Chat chat = chatRepo.findDmBetween(me.getId(), other.getId())
            .orElseGet(() -> {
                Chat c = new Chat();
                c.setType(Chat.Type.DM);
                Chat saved = chatRepo.save(c);
                addParticipant(saved, me);
                addParticipant(saved, other);
                return saved;
            });
        return ChatDto.from(chat);
    }

    public void assertAccessByChatId(Long chatId, User user) {
        Chat chat = chatRepo.findById(chatId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chat not found"));
        assertRoomAccess(chat, user);
    }

    public void assertRoomAccess(Chat chat, User user) {
        if (chat.getType() == Chat.Type.ROOM) {
            ChatRoom room = roomRepo.findById(chat.getRoomId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));
            if (!roomMemberRepo.existsByRoomAndUser(room, user))
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a member of this room");
        } else {
            if (!participantRepo.existsByChatAndUser(chat, user))
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a participant of this chat");
        }
    }

    private void addParticipant(Chat chat, User user) {
        if (!participantRepo.existsByChatAndUser(chat, user)) {
            ChatParticipant p = new ChatParticipant();
            p.setChat(chat);
            p.setUser(user);
            participantRepo.save(p);
        }
    }
}
