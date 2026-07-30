package com.farm.equipmentrental.service;

import com.farm.equipmentrental.entity.TransactionLog;
import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.enums.TransactionType;
import com.farm.equipmentrental.repository.TransactionLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TransactionLogService {

    @Autowired
    private TransactionLogRepository transactionLogRepository;

    public TransactionLog logTransaction(User user, TransactionType action, String description) {
        TransactionLog log = new TransactionLog(user, action, description);
        return transactionLogRepository.save(log);
    }

    public List<TransactionLog> getUserTransactions(User user) {
        return transactionLogRepository.findByUserOrderByTimestampDesc(user);
    }

    public Page<TransactionLog> getAllTransactions(Pageable pageable) {
        return transactionLogRepository.findAllByOrderByTimestampDesc(pageable);
    }

    // Add any other methods you need...
}
