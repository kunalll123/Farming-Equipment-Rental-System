package com.farm.equipmentrental.service;

import com.farm.equipmentrental.entity.RentalOrder;
import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.repository.RentalOrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class EarningService {

    @Autowired
    private RentalOrderRepository rentalOrderRepository;

    public double getTotalEarningsForUser(User owner) {

        // fetch all APPROVED orders where this user's equipment was rented
        List<RentalOrder> orders = rentalOrderRepository.findOrdersForOwnerEquipment(owner);

        double total = 0;

        for (RentalOrder order : orders) {
            if (order.getApprovalStatus().name().equals("APPROVED") &&
                    order.getEndDate().isBefore(LocalDate.now())) {

                total += order.getRentAmount().doubleValue() -
                        order.getPlatformFee().doubleValue();
            }
        }

        return total;
    }
}
