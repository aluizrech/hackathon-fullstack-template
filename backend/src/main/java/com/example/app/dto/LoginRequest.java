package com.example.app.dto;

public class LoginRequest {
    private String email;
    private String password;
    private boolean keepMeSignedIn;

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public boolean isKeepMeSignedIn() { return keepMeSignedIn; }
    public void setKeepMeSignedIn(boolean keepMeSignedIn) { this.keepMeSignedIn = keepMeSignedIn; }
}
