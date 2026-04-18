package com.example.app.service;

import com.example.app.dto.AuthResponse;
import com.example.app.dto.LoginRequest;
import com.example.app.dto.RegisterRequest;
import com.example.app.entity.AuthToken;
import com.example.app.entity.User;
import com.example.app.repository.AuthTokenRepository;
import com.example.app.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AuthService {

    @Autowired private UserRepository userRepo;
    @Autowired private AuthTokenRepository tokenRepo;
    @Autowired private PasswordEncoder passwordEncoder;

    @Transactional
    public AuthResponse register(RegisterRequest req, String ip, String userAgent) {
        if (userRepo.existsByEmail(req.getEmail().toLowerCase().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use");
        }
        if (userRepo.existsByUsername(req.getUsername().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
        }

        User user = new User();
        user.setEmail(req.getEmail().toLowerCase().trim());
        user.setUsername(req.getUsername().trim());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user = userRepo.save(user);

        return issueToken(user, false, ip, userAgent);
    }

    @Transactional
    public AuthResponse login(LoginRequest req, String ip, String userAgent) {
        User user = userRepo.findByEmail(req.getEmail().toLowerCase().trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        return issueToken(user, req.isKeepMeSignedIn(), ip, userAgent);
    }

    @Transactional
    public void logout(String token) {
        tokenRepo.deleteByToken(token);
    }

    private AuthResponse issueToken(User user, boolean keepMeSignedIn, String ip, String userAgent) {
        AuthToken authToken = new AuthToken();
        authToken.setUser(user);
        authToken.setToken(UUID.randomUUID().toString());
        authToken.setExpiresAt(keepMeSignedIn
            ? LocalDateTime.now().plusDays(30)
            : LocalDateTime.now().plusHours(24));
        authToken.setLastActivityAt(LocalDateTime.now());
        authToken.setIpAddress(ip);
        authToken.setUserAgent(userAgent != null && userAgent.length() > 512
            ? userAgent.substring(0, 512) : userAgent);
        tokenRepo.save(authToken);

        AuthResponse res = new AuthResponse();
        res.setToken(authToken.getToken());
        res.setUsername(user.getUsername());
        res.setEmail(user.getEmail());
        res.setExpiresAt(authToken.getExpiresAt());
        return res;
    }
}
