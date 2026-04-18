package com.example.app.controller;

import com.example.app.dto.PresenceDto;
import com.example.app.dto.SessionDto;
import com.example.app.entity.User;
import com.example.app.service.SessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class SessionController {

    @Autowired private SessionService sessionService;

    @PostMapping("/api/sessions/activity")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateActivity(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            sessionService.updateActivity(authHeader.substring(7));
        }
    }

    @GetMapping("/api/sessions")
    public List<SessionDto> getActiveSessions(
            Authentication authentication,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        User user = (User) authentication.getPrincipal();
        String currentToken = (authHeader != null && authHeader.startsWith("Bearer "))
            ? authHeader.substring(7) : null;
        return sessionService.getActiveSessions(user, currentToken);
    }

    @DeleteMapping("/api/sessions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logoutSession(@PathVariable Long id, Authentication authentication) {
        User user = (User) authentication.getPrincipal();
        sessionService.logoutSession(id, user);
    }

    @GetMapping("/api/users/{id}/presence")
    public PresenceDto getUserPresence(@PathVariable Long id) {
        return sessionService.getUserPresenceDto(id);
    }
}
