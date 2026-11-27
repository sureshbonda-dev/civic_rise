package com.civicrise.notification.controller;
import java.util.List;
import com.civicrise.notification.model.Notification;
import com.civicrise.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "View and manage notifications for the signed-in citizen.")
@SecurityRequirement(name = "bearerAuth")
public class NotificationController{
 private final NotificationService service;
 public NotificationController(NotificationService service){this.service=service;}

 @Operation(summary = "List my notifications", description = "Returns notifications belonging to the authenticated account.")
 @GetMapping public List<Notification> list(@AuthenticationPrincipal Jwt jwt){return service.forUser(jwt.getSubject());}

 @Operation(summary = "Get unread notification count", description = "Returns the number of unread notifications for the authenticated account.")
 @GetMapping("/unread-count") public UnreadCount unread(@AuthenticationPrincipal Jwt jwt){return new UnreadCount(service.unreadCount(jwt.getSubject()));}

 @Operation(summary = "Mark a notification as read", description = "Marks the specified notification as read if it belongs to the authenticated account.")
 @ApiResponse(responseCode = "404", description = "Notification does not exist or belongs to another account.")
 @PatchMapping("/{id}/read") public Notification markRead(@PathVariable String id,@AuthenticationPrincipal Jwt jwt){return service.markRead(id,jwt.getSubject());}
 public record UnreadCount(long count){}
}
