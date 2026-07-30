package com.farm.equipmentrental.service;

import com.farm.equipmentrental.entity.Equipment;
import com.farm.equipmentrental.entity.RentalOrder;
import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.enums.ApprovalStatus;
import com.farm.equipmentrental.enums.NotificationType;
import com.farm.equipmentrental.enums.TransactionType;
import com.farm.equipmentrental.repository.RentalOrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class RentalOrderService {

        @Autowired
        private RentalOrderRepository rentalOrderRepository;

        @Autowired
        private NotificationService notificationService;

        @Autowired
        private TransactionLogService transactionLogService;

        /**
         * ✅ Create a rental order when user submits rental request
         */
        public RentalOrder createRentalOrder(Equipment equipment, User renter,
                        LocalDate startDate, LocalDate endDate, String notes) {

                // Check availability before creating
                if (!isEquipmentAvailable(equipment.getId(), startDate, endDate)) {
                        throw new RuntimeException(
                                        "❌ Equipment is already booked for the selected period. Please choose different dates.");
                }

                long days = ChronoUnit.DAYS.between(startDate, endDate) + 1;

                // ✅ Calculate amounts
                BigDecimal rentAmount = equipment.getDailyRentPrice()
                                .multiply(BigDecimal.valueOf(days));

                BigDecimal platformFee = rentAmount.multiply(BigDecimal.valueOf(0.10)); // 10%
                BigDecimal depositAmount = equipment.getDepositAmount() != null ? equipment.getDepositAmount()
                                : BigDecimal.ZERO;

                BigDecimal totalAmount = rentAmount.add(platformFee).add(depositAmount);

                // ✅ Create rental order with breakdown
                RentalOrder order = new RentalOrder(equipment, renter, startDate, endDate, (int) days, totalAmount);
                order.setRentAmount(rentAmount);
                order.setPlatformFee(platformFee);
                order.setDepositAmount(depositAmount);
                order.setTotalAmount(totalAmount);
                order.setNotes(notes);

                RentalOrder savedOrder = rentalOrderRepository.save(order);

                // Log transaction
                transactionLogService.logTransaction(
                                renter, TransactionType.RENTAL_REQUEST_CREATED,
                                "Rental order created for equipment: " + equipment.getName() +
                                                " | Rent=" + rentAmount + ", Deposit=" + depositAmount + ", Fee="
                                                + platformFee);

                // Notify equipment owner
                notificationService.createNotification(
                                equipment.getOwner(),
                                "📢 New rental request for your equipment: " + equipment.getName() +
                                                " from " + renter.getUsername(),
                                NotificationType.RENTAL_REQUEST);

                return savedOrder;
        }

        /**
         * ✅ Approve rental order by Admin
         */
        public RentalOrder approveRentalOrder(Long orderId, User admin) {
                RentalOrder order = rentalOrderRepository.findById(orderId)
                                .orElseThrow(() -> new RuntimeException("Rental order not found"));

                order.setApprovalStatus(ApprovalStatus.APPROVED);
                order.setApprovedBy(admin);

                RentalOrder savedOrder = rentalOrderRepository.save(order);

                // Notify renter
                notificationService.createNotification(
                                order.getRenter(),
                                "✅ Your rental request for " + order.getEquipment().getName() +
                                                " has been approved. You can now proceed with payment.",
                                NotificationType.APPROVAL);

                // Log approval
                transactionLogService.logTransaction(
                                admin, TransactionType.RENTAL_APPROVED,
                                "Rental order approved for equipment: " + order.getEquipment().getName());

                return savedOrder;
        }

        /**
         * ✅ Reject rental order by Admin
         */
        public RentalOrder rejectRentalOrder(Long orderId, String reason, User admin) {
                RentalOrder order = rentalOrderRepository.findById(orderId)
                                .orElseThrow(() -> new RuntimeException("Rental order not found"));

                order.setApprovalStatus(ApprovalStatus.REJECTED);
                order.setRejectionReason(reason);
                order.setApprovedBy(admin);

                RentalOrder savedOrder = rentalOrderRepository.save(order);

                // Notify renter
                notificationService.createNotification(
                                order.getRenter(),
                                "❌ Your rental request for " + order.getEquipment().getName() +
                                                " has been rejected. Reason: " + reason,
                                NotificationType.REJECTION);

                // Log rejection
                transactionLogService.logTransaction(
                                admin, TransactionType.RENTAL_REJECTED,
                                "Rental order rejected for equipment: " + order.getEquipment().getName());

                return savedOrder;
        }

        /**
         * ✅ Get all rental orders of a renter
         */
        public List<RentalOrder> getUserRentalOrders(User renter) {
                return rentalOrderRepository.findByRenter(renter);
        }

        /**
         * ✅ Get rental requests for an owner’s equipment
         */
        public List<RentalOrder> getOwnerRentalRequests(User owner) {
                return rentalOrderRepository.findOrdersForOwnerEquipment(owner);
        }

        /**
         * ✅ Get pending rental orders (for admin dashboard)
         */
        public List<RentalOrder> getPendingRentalOrders() {
                return rentalOrderRepository.findByApprovalStatus(ApprovalStatus.PENDING);
        }

        public long countPendingRentalOrders() {
                return rentalOrderRepository.countByApprovalStatus(ApprovalStatus.PENDING);
        }

        public Optional<RentalOrder> findById(Long id) {
                return rentalOrderRepository.findById(id);
        }

        // ---------------- Dashboard Stats ----------------
        public long getTotalOrders() {
                return rentalOrderRepository.count();
        }

        // ---------------- Helper / list methods ----------------
        /**
         * Return all RentalOrder records. Useful for admin listing.
         */
        public List<RentalOrder> findAllOrders() {
                return rentalOrderRepository.findAll();
        }

        public long getOrdersThisMonth() {
                LocalDateTime startOfMonth = LocalDateTime.now()
                                .withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
                return rentalOrderRepository.countOrdersFromDate(startOfMonth);
        }

        public Double getTotalRevenue() {
                Double revenue = rentalOrderRepository.getTotalRevenue();
                return revenue != null ? revenue : 0.0;
        }

        public Double getRevenueThisMonth() {
                LocalDateTime startOfMonth = LocalDateTime.now()
                                .withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
                Double revenue = rentalOrderRepository.getRevenueFromDate(startOfMonth);
                return revenue != null ? revenue : 0.0;
        }

        /**
         * ✅ Availability Check
         * Ensures equipment is not double-booked for overlapping dates
         */
        public boolean isEquipmentAvailable(Long equipmentId, LocalDate startDate, LocalDate endDate) {
                List<RentalOrder> existingOrders = rentalOrderRepository.findByEquipmentIdAndApprovalStatus(equipmentId,
                                ApprovalStatus.APPROVED);

                for (RentalOrder order : existingOrders) {
                        // Overlap condition: (start <= existingEnd) && (end >= existingStart)
                        if (!(endDate.isBefore(order.getStartDate()) || startDate.isAfter(order.getEndDate()))) {
                                return false; // conflict found
                        }
                }
                return true; // no conflict
        }

        // 🔥 NEW METHOD: Fetch Active Rentals for a User
        public List<RentalOrder> getActiveRentalsForUser(User user) {
                return rentalOrderRepository.findActiveRentalsForUser(user);
        }

}
