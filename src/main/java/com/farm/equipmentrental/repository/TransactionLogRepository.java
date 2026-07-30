package com.farm.equipmentrental.repository;

import com.farm.equipmentrental.entity.TransactionLog;
import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.enums.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TransactionLogRepository extends JpaRepository<TransactionLog, Long> {
    List<TransactionLog> findByUserOrderByTimestampDesc(User user);
    List<TransactionLog> findByActionOrderByTimestampDesc(TransactionType action);
    Page<TransactionLog> findAllByOrderByTimestampDesc(Pageable pageable);

    @Query("""
        SELECT t FROM TransactionLog t 
        WHERE (:user IS NULL OR t.user = :user) 
        AND (:action IS NULL OR t.action = :action)
        AND (:fromDate IS NULL OR t.timestamp >= :fromDate)
        AND (:toDate IS NULL OR t.timestamp <= :toDate)
        ORDER BY t.timestamp DESC
        """)
    Page<TransactionLog> findTransactionLogs(
        @Param("user") User user,
        @Param("action") TransactionType action,
        @Param("fromDate") LocalDateTime fromDate,
        @Param("toDate") LocalDateTime toDate,
        Pageable pageable
    );
}