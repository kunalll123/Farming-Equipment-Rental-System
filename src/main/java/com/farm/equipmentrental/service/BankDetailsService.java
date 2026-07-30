package com.farm.equipmentrental.service;

import com.farm.equipmentrental.entity.BankDetails;
import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.repository.BankDetailsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional
public class BankDetailsService {

    @Autowired
    private BankDetailsRepository bankDetailsRepository;

    /**
     * Save or update bank details for a user
     */
    public BankDetails saveBankDetails(User user, BankDetails details) {
        // If user already has details, update instead of inserting duplicate
        Optional<BankDetails> existing = bankDetailsRepository.findByUser(user);

        if (existing.isPresent()) {
            BankDetails bank = existing.get();
            bank.setAccountNumber(details.getAccountNumber());
            bank.setIfscCode(details.getIfscCode());
            bank.setBankName(details.getBankName());
            bank.setAccountHolderName(details.getAccountHolderName());
            bank.setUpiId(details.getUpiId());
            return bankDetailsRepository.save(bank);
        } else {
            details.setUser(user);
            return bankDetailsRepository.save(details);
        }
    }

    /**
     * Get bank details for a user
     */
    public Optional<BankDetails> getBankDetailsByUser(User user) {
        return bankDetailsRepository.findByUser(user);
    }

    /**
     * Check if bank details exist
     */
    public boolean hasBankDetails(User user) {
        return bankDetailsRepository.findByUser(user).isPresent();
    }

    // 🔹 Convenience methods for controllers that expect simpler names

    public Optional<BankDetails> findByUser(User user) {
        return bankDetailsRepository.findByUser(user);
    }

    public BankDetails save(BankDetails details) {
        return bankDetailsRepository.save(details);
    }
}
