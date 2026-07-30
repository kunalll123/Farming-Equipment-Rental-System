package com.farm.equipmentrental.service;

import com.farm.equipmentrental.dto.NotificationDTO;
import com.farm.equipmentrental.entity.Notification;
import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.enums.NotificationType;
import com.farm.equipmentrental.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    public Notification createNotification(User user, String message, NotificationType type) {
        Notification notification = new Notification(user, message, type);
        return notificationRepository.save(notification);
    }

    public List<NotificationDTO> getUserNotifications(User user) {
        return notificationRepository.findByUserOrderByCreatedDateDesc(user)
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public List<NotificationDTO> getRecentNotifications(User user) {
        return notificationRepository.findTop10ByUserOrderByCreatedDateDesc(user, PageRequest.of(0, 10))
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public long getUnreadCount(User user) {
        return notificationRepository.countByUserAndIsReadFalse(user);
    }

    public void markAsRead(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found"));
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    public void markAllAsRead(User user) {
        notificationRepository.markAllAsRead(user); // efficient bulk update
    }

    private NotificationDTO convertToDTO(Notification notification) {
        return new NotificationDTO(
                notification.getId(),
                notification.getMessage(),
                notification.getType(),
                notification.isRead(),
                notification.getCreatedDate());
    }
}
