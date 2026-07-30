package com.farm.equipmentrental.dto;

import com.farm.equipmentrental.enums.NotificationType;
import java.time.LocalDateTime;

public record NotificationDTO(
    Long id,
    String message,
    NotificationType type,
    boolean isRead,
    LocalDateTime createdDate
) {}