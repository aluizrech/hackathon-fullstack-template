package com.example.app.controller;

import com.example.app.dto.ChatDto;
import com.example.app.service.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chats")
public class ChatController {

    @Autowired private ChatService chatService;

    @PostMapping("/room/{roomId}")
    public ChatDto getRoomChat(@PathVariable Long roomId) {
        return chatService.getOrCreateRoomChat(roomId);
    }

    @PostMapping("/dm/{userId}")
    public ChatDto getDmChat(@PathVariable Long userId) {
        return chatService.getOrCreateDmChat(userId);
    }
}
