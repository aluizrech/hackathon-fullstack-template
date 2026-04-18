package com.example.app.service;

import com.example.app.dto.PresenceDto;
import com.example.app.dto.SessionDto;
import com.example.app.entity.AuthToken;
import com.example.app.entity.PresenceStatus;
import com.example.app.entity.User;
import com.example.app.repository.AuthTokenRepository;
import com.example.app.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SessionService {

    @Autowired private AuthTokenRepository tokenRepo;
    @Autowired private UserRepository userRepo;

    @Value("${app.presence.active-seconds:60}")
    private int activeSeconds;

    @Transactional
    public void updateActivity(String token) {
        tokenRepo.findByToken(token).ifPresent(t -> {
            t.setLastActivityAt(LocalDateTime.now());
            tokenRepo.save(t);
        });
    }

    public PresenceStatus getUserPresence(Long userId) {
        List<AuthToken> sessions = tokenRepo.findByUserIdAndExpiresAtAfter(userId, LocalDateTime.now());
        if (sessions.isEmpty()) return PresenceStatus.OFFLINE;
        LocalDateTime threshold = LocalDateTime.now().minusSeconds(activeSeconds);
        boolean anyOnline = sessions.stream()
            .filter(s -> s.getLastActivityAt() != null)
            .anyMatch(s -> s.getLastActivityAt().isAfter(threshold));
        return anyOnline ? PresenceStatus.ONLINE : PresenceStatus.AFK;
    }

    public PresenceDto getUserPresenceDto(Long userId) {
        User user = userRepo.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        PresenceStatus status = getUserPresence(userId);
        return new PresenceDto(user.getId(), user.getUsername(), status.name());
    }

    public List<SessionDto> getActiveSessions(User user, String currentToken) {
        List<AuthToken> sessions = tokenRepo.findByUserAndExpiresAtAfter(user, LocalDateTime.now());
        return sessions.stream().map(s -> toDto(s, currentToken)).collect(Collectors.toList());
    }

    @Transactional
    public void logoutSession(Long sessionId, User user) {
        AuthToken session = tokenRepo.findByIdAndUser(sessionId, user)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found"));
        tokenRepo.delete(session);
    }

    private SessionDto toDto(AuthToken token, String currentToken) {
        SessionDto dto = new SessionDto();
        dto.setId(token.getId());
        dto.setUserAgent(token.getUserAgent());
        dto.setIpAddress(token.getIpAddress());
        dto.setLastActivityAt(token.getLastActivityAt());
        dto.setCreatedAt(token.getCreatedAt());
        dto.setCurrent(token.getToken().equals(currentToken));
        return dto;
    }
}
