package com.example.app.controller;

import com.example.app.dto.MessageDto;
import com.example.app.dto.SendMessageRequest;
import com.example.app.dto.UnreadCountDto;
import com.example.app.service.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    @Autowired private MessageService messageService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MessageDto send(@RequestBody SendMessageRequest req) {
        return messageService.send(req);
    }

    @GetMapping
    public List<MessageDto> getMessages(
        @RequestParam Long chatId,
        @RequestParam(required = false) Long beforeId,
        @RequestParam(defaultValue = "50") int limit
    ) {
        return messageService.getMessages(chatId, beforeId, limit);
    }

    @PutMapping("/{id}")
    public MessageDto edit(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return messageService.edit(id, body.get("content"));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        messageService.delete(id);
    }

    @PostMapping("/{chatId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@PathVariable Long chatId) {
        messageService.markRead(chatId);
    }

    @GetMapping("/unread")
    public List<UnreadCountDto> getUnreadCounts() {
        return messageService.getUnreadCounts();
    }
}
