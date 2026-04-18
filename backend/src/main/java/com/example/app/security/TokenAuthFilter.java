package com.example.app.security;

import com.example.app.entity.AuthToken;
import com.example.app.repository.AuthTokenRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

public class TokenAuthFilter extends OncePerRequestFilter {

    private final AuthTokenRepository tokenRepo;

    public TokenAuthFilter(AuthTokenRepository tokenRepo) {
        this.tokenRepo = tokenRepo;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        // Also accept token as query param for browser-native requests (e.g. <img src>)
        if (header == null) {
            String qp = request.getParameter("token");
            if (qp != null) header = "Bearer " + qp;
        }
        if (header != null && header.startsWith("Bearer ")) {
            String tokenValue = header.substring(7);
            Optional<AuthToken> found = tokenRepo.findByToken(tokenValue);
            if (found.isPresent() && found.get().getExpiresAt().isAfter(LocalDateTime.now())) {
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    found.get().getUser(), null, Collections.emptyList()
                );
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }
        chain.doFilter(request, response);
    }
}
