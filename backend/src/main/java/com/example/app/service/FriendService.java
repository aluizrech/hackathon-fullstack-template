package com.example.app.service;

import com.example.app.dto.*;
import com.example.app.entity.*;
import com.example.app.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class FriendService {

    private final FriendRequestRepository requestRepo;
    private final FriendshipRepository friendshipRepo;
    private final UserBanRepository banRepo;
    private final UserRepository userRepo;
    private final SimpMessagingTemplate ws;
    private final SessionService sessionService;

    public FriendService(FriendRequestRepository requestRepo, FriendshipRepository friendshipRepo,
                         UserBanRepository banRepo, UserRepository userRepo, SimpMessagingTemplate ws,
                         SessionService sessionService) {
        this.requestRepo = requestRepo;
        this.friendshipRepo = friendshipRepo;
        this.banRepo = banRepo;
        this.userRepo = userRepo;
        this.ws = ws;
        this.sessionService = sessionService;
    }

    private User me() {
        return (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    @Transactional
    public FriendRequestDto sendRequest(String targetUsername, String message) {
        User sender = me();
        User target = userRepo.findByUsername(targetUsername)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (sender.getId().equals(target.getId()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot send request to yourself");

        if (friendshipRepo.existsBetween(sender.getId(), target.getId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already friends");

        if (banRepo.existsBanBetween(sender, target))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot send request: ban exists");

        // Only a PENDING request in the same direction blocks re-sending
        if (requestRepo.findPendingBySenderAndReceiver(sender, target).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Friend request already pending");

        // If target already has a PENDING request to us, auto-accept instead of creating a new one
        var existingReverse = requestRepo.findPendingBySenderAndReceiver(target, sender);
        if (existingReverse.isPresent()) {
            return acceptRequest(existingReverse.get().getId());
        }

        // Reuse a stale record (REJECTED/ACCEPTED) if one exists. A plain DELETE + INSERT
        // inside the same transaction can hit the unique (sender_id, receiver_id) constraint
        // because Hibernate may flush the INSERT before the DELETE. Updating the existing row
        // avoids that problem entirely.
        var stale = requestRepo.findBySenderAndReceiver(sender, target);
        FriendRequest req;
        if (stale.isPresent()) {
            req = stale.get();
            req.setStatus(FriendRequest.Status.PENDING);
            req.setMessage(message);
        } else {
            req = new FriendRequest();
            req.setSender(sender);
            req.setReceiver(target);
            req.setMessage(message);
        }
        requestRepo.save(req);

        notify(target.getUsername(), "FRIEND_REQUEST", FriendRequestDto.from(req));
        return FriendRequestDto.from(req);
    }

    @Transactional
    public FriendRequestDto acceptRequest(Long requestId) {
        User me = me();
        FriendRequest req = requestRepo.findById(requestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found"));

        if (!req.getReceiver().getId().equals(me.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your request");

        if (req.getStatus() != FriendRequest.Status.PENDING)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Request is not pending");

        req.setStatus(FriendRequest.Status.ACCEPTED);
        requestRepo.save(req);

        createFriendship(req.getSender(), req.getReceiver());

        notify(req.getSender().getUsername(), "FRIEND_ACCEPTED", FriendRequestDto.from(req));
        return FriendRequestDto.from(req);
    }

    @Transactional
    public FriendRequestDto rejectRequest(Long requestId) {
        User me = me();
        FriendRequest req = requestRepo.findById(requestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found"));

        if (!req.getReceiver().getId().equals(me.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your request");

        if (req.getStatus() != FriendRequest.Status.PENDING)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Request is not pending");

        req.setStatus(FriendRequest.Status.REJECTED);
        requestRepo.save(req);

        notify(req.getSender().getUsername(), "FRIEND_REJECTED", Map.of("requestId", requestId));
        return FriendRequestDto.from(req);
    }

    @Transactional
    public void cancelRequest(Long requestId) {
        User me = me();
        FriendRequest req = requestRepo.findById(requestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found"));

        if (!req.getSender().getId().equals(me.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the sender can cancel this request");

        if (req.getStatus() != FriendRequest.Status.PENDING)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Request is not pending");

        requestRepo.delete(req);
        notify(req.getReceiver().getUsername(), "FRIEND_REQUEST_CANCELLED", Map.of("requestId", requestId));
    }

    public List<FriendDto> listFriends() {
        User me = me();
        return friendshipRepo.findAllByUserId(me.getId()).stream()
            .map(f -> {
                FriendDto dto = FriendDto.from(f, me);
                dto.setPresenceStatus(sessionService.getUserPresence(dto.getUserId()).name());
                return dto;
            })
            .collect(Collectors.toList());
    }

    public List<FriendRequestDto> listRequests() {
        return requestRepo.findPendingByUser(me()).stream()
            .map(FriendRequestDto::from)
            .collect(Collectors.toList());
    }

    @Transactional
    public void removeFriend(Long friendshipId) {
        User me = me();
        Friendship f = friendshipRepo.findById(friendshipId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Friendship not found"));

        if (!f.getUser1().getId().equals(me.getId()) && !f.getUser2().getId().equals(me.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your friendship");

        friendshipRepo.delete(f);
    }

    @Transactional
    public UserBanDto banUser(Long targetUserId) {
        User me = me();
        User target = userRepo.findById(targetUserId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (me.getId().equals(target.getId()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot ban yourself");

        if (banRepo.findByBannerAndBanned(me, target).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already banned");

        // Remove friendship if it exists
        removeFriendshipBetween(me.getId(), target.getId());
        // Cancel any pending requests between them
        requestRepo.findAllBetweenUsers(me, target).forEach(r -> {
            r.setStatus(FriendRequest.Status.REJECTED);
            requestRepo.save(r);
        });

        UserBan ban = new UserBan();
        ban.setBanner(me);
        ban.setBanned(target);
        banRepo.save(ban);

        notify(target.getUsername(), "USER_BANNED", Map.of("byUserId", me.getId(), "byUsername", me.getUsername()));
        return UserBanDto.from(ban);
    }

    @Transactional
    public void unbanUser(Long targetUserId) {
        User me = me();
        User target = userRepo.findById(targetUserId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        UserBan ban = banRepo.findByBannerAndBanned(me, target)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ban not found"));

        banRepo.delete(ban);
    }

    public List<UserBanDto> listBans() {
        return banRepo.findByBanner(me()).stream()
            .map(UserBanDto::from)
            .collect(Collectors.toList());
    }

    public boolean canMessage(Long targetUserId) {
        User me = me();
        User target = userRepo.findById(targetUserId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (!friendshipRepo.existsBetween(me.getId(), target.getId())) return false;
        if (banRepo.existsBanBetween(me, target)) return false;
        return true;
    }

    private void createFriendship(User a, User b) {
        // Normalize: smaller id is user1
        User user1 = a.getId() < b.getId() ? a : b;
        User user2 = a.getId() < b.getId() ? b : a;

        if (friendshipRepo.findByUser1IdAndUser2Id(user1.getId(), user2.getId()).isEmpty()) {
            Friendship f = new Friendship();
            f.setUser1(user1);
            f.setUser2(user2);
            friendshipRepo.save(f);
        }
    }

    private void removeFriendshipBetween(Long aId, Long bId) {
        Long u1 = Math.min(aId, bId);
        Long u2 = Math.max(aId, bId);
        friendshipRepo.findByUser1IdAndUser2Id(u1, u2).ifPresent(friendshipRepo::delete);
    }

    private void notify(String username, String type, Object payload) {
        try {
            Map<String, Object> event = Map.of("type", type, "data", payload);
            ws.convertAndSendToUser(username, "/queue/notifications", event);
            ws.convertAndSendToUser(username, "/queue/friends", event);
        } catch (Exception ignored) {}
    }
}
