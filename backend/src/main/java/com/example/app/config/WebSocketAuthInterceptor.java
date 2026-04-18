package com.example.app.config;

import com.example.app.repository.AuthTokenRepository;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;

import java.time.LocalDateTime;

public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final AuthTokenRepository tokenRepo;

    public WebSocketAuthInterceptor(AuthTokenRepository tokenRepo) {
        this.tokenRepo = tokenRepo;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String auth = accessor.getFirstNativeHeader("Authorization");
            if (auth != null && auth.startsWith("Bearer ")) {
                String token = auth.substring(7);
                tokenRepo.findByToken(token).ifPresent(t -> {
                    if (t.getExpiresAt().isAfter(LocalDateTime.now())) {
                        String username = t.getUser().getUsername();
                        accessor.setUser(() -> username);
                    }
                });
            }
        }
        return message;
    }
}
