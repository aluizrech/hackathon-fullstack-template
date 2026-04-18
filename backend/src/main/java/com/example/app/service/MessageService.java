package com.example.app.service;

import com.example.app.dto.MessageDto;
import com.example.app.dto.SendMessageRequest;
import com.example.app.dto.UnreadCountDto;
import com.example.app.entity.*;
import com.example.app.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MessageService {

    private static final int PAGE_SIZE = 50;

    @Autowired private MessageRepository messageRepo;
    @Autowired private ChatRepository chatRepo;
    @Autowired private ChatParticipantRepository participantRepo;
    @Autowired private RoomMemberRepository roomMemberRepo;
    @Autowired private RoomAdminRepository roomAdminRepo;
    @Autowired private ChatRoomRepository roomRepo;
    @Autowired private ChatService chatService;
    @Autowired private AttachmentService attachmentService;
    @Autowired private com.example.app.repository.AttachmentRepository attachmentRepo;
    @Autowired private SimpMessagingTemplate ws;

    private User me() {
        return (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    @Transactional
    public MessageDto send(SendMessageRequest req) {
        User me = me();
        Chat chat = getChat(req.getChatId());
        chatService.assertRoomAccess(chat, me);

        String content = req.getContent() == null ? "" : req.getContent().trim();
        boolean hasAttachments = req.getAttachmentIds() != null && !req.getAttachmentIds().isEmpty();
        if (content.isEmpty() && !hasAttachments)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message content is required");
        if (content.length() > 3072)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message too long (max 3 KB)");

        Message msg = new Message();
        msg.setChat(chat);
        msg.setSender(me);
        msg.setContent(content);
        msg.setReplyToId(req.getReplyToId());
        msg.setClientId(req.getClientId());
        msg = messageRepo.save(msg);

        // Link uploaded attachments to this message
        if (req.getAttachmentIds() != null && !req.getAttachmentIds().isEmpty()) {
            final Long msgId = msg.getId();
            req.getAttachmentIds().forEach(aid -> {
                com.example.app.entity.Attachment a = attachmentRepo.findById(aid).orElse(null);
                if (a != null && a.getChatId().equals(chat.getId()) && a.getMessageId() == null) {
                    a.setMessageId(msgId);
                    attachmentRepo.save(a);
                }
            });
        }

        MessageDto dto = buildDto(msg);
        broadcast(chat.getId(), "NEW_MESSAGE", dto);
        notifyParticipants(chat, me.getId(), chat.getId());
        return dto;
    }

    @Transactional
    public MessageDto edit(Long messageId, String newContent) {
        User me = me();
        Message msg = getMessage(messageId);
        if (!msg.getSender().getId().equals(me.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot edit someone else's message");
        if (msg.isDeleted())
            throw new ResponseStatusException(HttpStatus.GONE, "Message has been deleted");

        String content = newContent == null ? "" : newContent.trim();
        if (content.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message content is required");
        if (content.length() > 3072)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message too long (max 3 KB)");

        msg.setContent(content);
        msg.setEdited(true);
        msg.setUpdatedAt(LocalDateTime.now());
        msg = messageRepo.save(msg);

        MessageDto dto = buildDto(msg);
        broadcast(msg.getChat().getId(), "EDIT_MESSAGE", dto);
        return dto;
    }

    @Transactional
    public void delete(Long messageId) {
        User me = me();
        Message msg = getMessage(messageId);
        Chat chat = msg.getChat();

        boolean isAuthor = msg.getSender().getId().equals(me.getId());
        boolean isAdmin = false;
        if (chat.getType() == Chat.Type.ROOM) {
            ChatRoom room = roomRepo.findById(chat.getRoomId()).orElse(null);
            if (room != null) isAdmin = roomAdminRepo.existsByRoomAndUser(room, me);
        }

        if (!isAuthor && !isAdmin)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot delete this message");

        msg.setDeleted(true);
        msg.setUpdatedAt(LocalDateTime.now());
        messageRepo.save(msg);

        broadcast(chat.getId(), "DELETE_MESSAGE", Map.of("id", messageId, "chatId", chat.getId()));
    }

    public List<MessageDto> getMessages(Long chatId, Long beforeId, int limit) {
        User me = me();
        Chat chat = getChat(chatId);
        chatService.assertRoomAccess(chat, me);

        int pageSize = Math.min(Math.max(limit, 1), 100);
        List<Message> messages;
        if (beforeId != null) {
            messages = messageRepo.findByChatAndIdLessThanAndDeletedFalseOrderByIdDesc(
                chat, beforeId, PageRequest.of(0, pageSize));
        } else {
            messages = messageRepo.findByChatAndDeletedFalseOrderByIdDesc(
                chat, PageRequest.of(0, pageSize));
        }

        // Reverse to chronological order
        Collections.reverse(messages);

        // Batch-load reply previews
        Set<Long> replyIds = messages.stream()
            .filter(m -> m.getReplyToId() != null)
            .map(Message::getReplyToId)
            .collect(Collectors.toSet());
        Map<Long, Message> replyMap = replyIds.isEmpty() ? Collections.emptyMap()
            : messageRepo.findAllById(replyIds).stream()
                .collect(Collectors.toMap(Message::getId, m -> m));

        // Batch-load attachments
        Set<Long> msgIds = messages.stream().map(Message::getId).collect(Collectors.toSet());
        Map<Long, List<com.example.app.dto.AttachmentDto>> attachMap =
            attachmentService.getForMessages(msgIds);

        return messages.stream()
            .map(m -> {
                MessageDto dto = MessageDto.from(m, replyMap.get(m.getReplyToId()));
                List<com.example.app.dto.AttachmentDto> atts = attachMap.get(m.getId());
                if (atts != null && !atts.isEmpty()) dto.setAttachments(atts);
                return dto;
            })
            .collect(Collectors.toList());
    }

    @Transactional
    public void markRead(Long chatId) {
        User me = me();
        Chat chat = getChat(chatId);
        chatService.assertRoomAccess(chat, me);

        messageRepo.findFirstByChatOrderByIdDesc(chat).ifPresent(latest -> {
            // Upsert participant record so markRead works even if no prior record exists
            ChatParticipant p = participantRepo.findByChatAndUser(chat, me)
                .orElseGet(() -> {
                    ChatParticipant np = new ChatParticipant();
                    np.setChat(chat);
                    np.setUser(me);
                    return np;
                });
            p.setLastSeenMessageId(latest.getId());
            participantRepo.save(p);
        });

        // Notify other sessions of the same user so they also clear unread
        try {
            Map<String, Object> payload = new java.util.HashMap<>();
            payload.put("type", "CHAT_READ");
            payload.put("chatId", chatId);
            if (chat.getType() == Chat.Type.ROOM) payload.put("roomId", chat.getRoomId());
            ws.convertAndSendToUser(me.getUsername(), "/queue/notifications", payload);
        } catch (Exception ignored) {}
    }

    private MessageDto buildDto(Message msg) {
        Message replyTo = msg.getReplyToId() != null
            ? messageRepo.findById(msg.getReplyToId()).orElse(null)
            : null;
        MessageDto dto = MessageDto.from(msg, replyTo);
        List<com.example.app.dto.AttachmentDto> atts = attachmentRepo.findByMessageId(msg.getId())
            .stream().map(com.example.app.dto.AttachmentDto::from).collect(Collectors.toList());
        if (!atts.isEmpty()) dto.setAttachments(atts);
        return dto;
    }

    private Chat getChat(Long chatId) {
        return chatRepo.findById(chatId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chat not found"));
    }

    private Message getMessage(Long messageId) {
        return messageRepo.findById(messageId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));
    }

    @Transactional(readOnly = true)
    public List<UnreadCountDto> getUnreadCounts() {
        User me = me();
        List<UnreadCountDto> result = new ArrayList<>();

        // Room chats
        roomMemberRepo.findByUser(me).forEach(m -> {
            chatRepo.findByTypeAndRoomId(Chat.Type.ROOM, m.getRoom().getId()).ifPresent(chat -> {
                long lastSeen = participantRepo.findByChatAndUser(chat, me)
                    .map(p -> p.getLastSeenMessageId() != null ? p.getLastSeenMessageId() : 0L)
                    .orElse(0L);
                long count = messageRepo.countByChatAndIdGreaterThanAndDeletedFalse(chat, lastSeen);
                if (count > 0) result.add(new UnreadCountDto(chat.getId(), count));
            });
        });

        // DM chats
        participantRepo.findByUserWithChat(me).stream()
            .filter(p -> p.getChat().getType() == Chat.Type.DM)
            .forEach(p -> {
                long lastSeen = p.getLastSeenMessageId() != null ? p.getLastSeenMessageId() : 0L;
                long count = messageRepo.countByChatAndIdGreaterThanAndDeletedFalse(p.getChat(), lastSeen);
                if (count > 0) {
                    Long friendUserId = participantRepo.findByChat(p.getChat()).stream()
                        .map(ChatParticipant::getUser)
                        .filter(u -> !u.getId().equals(me.getId()))
                        .map(User::getId)
                        .findFirst()
                        .orElse(null);
                    result.add(new UnreadCountDto(p.getChat().getId(), count, friendUserId));
                }
            });

        return result;
    }

    private void notifyParticipants(Chat chat, Long senderUserId, Long chatId) {
        try {
            if (chat.getType() == Chat.Type.ROOM) {
                ChatRoom room = roomRepo.findById(chat.getRoomId()).orElse(null);
                if (room == null) return;
                // Include roomId so frontend can find the room without backendChatIds map
                Object payload = Map.of("type", "NEW_MESSAGE_NOTIFICATION",
                    "chatId", chatId, "roomId", chat.getRoomId());
                roomMemberRepo.findByRoom(room).forEach(m -> {
                    if (!m.getUser().getId().equals(senderUserId)) {
                        ws.convertAndSendToUser(m.getUser().getUsername(), "/queue/notifications", payload);
                    }
                });
            } else {
                // Include senderUserId so recipient can identify the DM partner
                Object payload = Map.of("type", "NEW_MESSAGE_NOTIFICATION",
                    "chatId", chatId, "senderUserId", senderUserId);
                participantRepo.findByChat(chat).forEach(p -> {
                    if (!p.getUser().getId().equals(senderUserId)) {
                        ws.convertAndSendToUser(p.getUser().getUsername(), "/queue/notifications", payload);
                    }
                });
            }
        } catch (Exception ignored) {}
    }

    private void broadcast(Long chatId, String type, Object data) {
        try { ws.convertAndSend("/topic/chat." + chatId, Map.of("type", type, "data", data)); }
        catch (Exception ignored) {}
    }
}
