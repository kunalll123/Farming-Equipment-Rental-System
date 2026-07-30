package com.farm.equipmentrental.repository;

import com.farm.equipmentrental.entity.BankDetails;
import com.farm.equipmentrental.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BankDetailsRepository extends JpaRepository<BankDetails, Long> {
    Optional<BankDetails> findByUser(User user);
}
