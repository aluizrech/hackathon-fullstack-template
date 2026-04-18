package com.example.app.config;

import com.example.app.dto.PresenceDto;
import com.example.app.entity.PresenceStatus;
import com.example.app.entity.User;
import com.example.app.repository.AuthTokenRepository;
import com.example.app.repository.UserRepository;
import com.example.app.service.SessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component
public class PresenceScheduler {

    @Autowired private SimpMessagingTemplate messaging;
    @Autowired private SessionService sessionService;
    @Autowired private AuthTokenRepository tokenRepo;
    @Autowired private UserRepository userRepo;

    private final Map<Long, PresenceStatus> lastKnown = new ConcurrentHashMap<>();

    // Only evaluate users who have/had sessions (not the entire user table)
    @Scheduled(fixedDelay = 30000)
    public void broadcastPresenceChanges() {
        List<Long> activeUserIds = tokenRepo.findAll().stream()
            .filter(t -> t.getExpiresAt().isAfter(LocalDateTime.now()))
            .map(t -> t.getUser().getId())
            .distinct()
            .collect(Collectors.toList());

        // Also include users who were previously known (to broadcast OFFLINE transition)
        lastKnown.keySet().forEach(id -> {
            if (!activeUserIds.contains(id)) activeUserIds.add(id);
        });

        for (Long userId : activeUserIds) {
            User user = userRepo.findById(userId).orElse(null);
            if (user == null) continue;

            PresenceStatus current = sessionService.getUserPresence(userId);
            PresenceStatus last = lastKnown.get(userId);

            if (current != last) {
                lastKnown.put(userId, current);
                messaging.convertAndSend("/topic/presence",
                    new PresenceDto(userId, user.getUsername(), current.name()));
            }
        }
    }
}
