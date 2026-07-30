package com.farm.equipmentrental.controller;

import com.farm.equipmentrental.dto.NotificationDTO;
import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.repository.UserRepository;
import com.farm.equipmentrental.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;
import java.util.List;

@Controller
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/user/notifications")
    public String viewNotifications(Principal principal, Model model) {
        User user = userRepository.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // ✅ Mark all unread notifications as read when user visits this page
        notificationService.markAllAsRead(user);

        // ✅ Fetch notifications after marking as read
        List<NotificationDTO> notifications = notificationService.getUserNotifications(user);

        // Always send fresh unread count (should be 0 after marking as read)
        long unreadCount = notificationService.getUnreadCount(user);

        model.addAttribute("notifications", notifications);
        model.addAttribute("unreadCount", unreadCount);

        return "user/notifications";
    }
}
