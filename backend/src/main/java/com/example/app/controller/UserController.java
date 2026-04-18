package com.example.app.controller;

import com.example.app.dto.ChangePasswordRequest;
import com.example.app.dto.UserProfileDto;
import com.example.app.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired private UserService userService;

    @GetMapping("/me")
    public UserProfileDto getProfile() {
        return userService.getProfile();
    }

    @PutMapping("/me/password")
    public ResponseEntity<Void> changePassword(@RequestBody ChangePasswordRequest req) {
        userService.changePassword(req.getCurrentPassword(), req.getNewPassword());
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteAccount(@RequestBody Map<String, String> body) {
        userService.deleteAccount(body.get("password"));
        return ResponseEntity.noContent().build();
    }
}
