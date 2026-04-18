package com.example.app.dto;

import java.time.LocalDateTime;

public class SessionDto {
    private Long id;
    private String userAgent;
    private String ipAddress;
    private LocalDateTime lastActivityAt;
    private LocalDateTime createdAt;
    private boolean current;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public LocalDateTime getLastActivityAt() { return lastActivityAt; }
    public void setLastActivityAt(LocalDateTime lastActivityAt) { this.lastActivityAt = lastActivityAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public boolean isCurrent() { return current; }
    public void setCurrent(boolean current) { this.current = current; }
}
