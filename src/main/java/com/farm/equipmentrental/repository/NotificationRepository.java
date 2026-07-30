package com.farm.equipmentrental.repository;

import com.farm.equipmentrental.entity.Notification;
import com.farm.equipmentrental.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserOrderByCreatedDateDesc(User user);

    Page<Notification> findByUserOrderByCreatedDateDesc(User user, Pageable pageable);

    @Query("SELECT n FROM Notification n WHERE n.user = ?1 AND n.isRead = false ORDER BY n.createdDate DESC")
    List<Notification> findUnreadByUser(User user);

    long countByUserAndIsReadFalse(User user);

    @Query("SELECT n FROM Notification n WHERE n.user = ?1 ORDER BY n.createdDate DESC")
    List<Notification> findTop10ByUserOrderByCreatedDateDesc(User user, Pageable pageable);

    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true WHERE n.user = :user AND n.isRead = false")
    void markAllAsRead(@Param("user") User user);
}
