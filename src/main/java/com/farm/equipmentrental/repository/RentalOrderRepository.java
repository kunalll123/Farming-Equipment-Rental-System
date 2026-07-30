package com.farm.equipmentrental.repository;

import com.farm.equipmentrental.entity.RentalOrder;
import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.enums.ApprovalStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RentalOrderRepository extends JpaRepository<RentalOrder, Long> {

    // ✅ Eager fetch orders with equipment to avoid LazyInitializationException
    @Query("SELECT r FROM RentalOrder r JOIN FETCH r.equipment WHERE r.renter = ?1")
    List<RentalOrder> findByRenter(User renter);

    List<RentalOrder> findByApprovalStatus(ApprovalStatus status);

    List<RentalOrder> findByPaymentStatus(String paymentStatus);

    @Query("SELECT r FROM RentalOrder r JOIN FETCH r.equipment WHERE r.equipment.owner = ?1 ORDER BY r.createdDate DESC")
    List<RentalOrder> findOrdersForOwnerEquipment(User owner);

    long countByApprovalStatus(ApprovalStatus status);

    long countByPaymentStatus(String paymentStatus);

    Optional<RentalOrder> findByRazorpayOrderId(String razorpayOrderId);

    @Query("SELECT COUNT(r) FROM RentalOrder r WHERE r.createdDate >= ?1")
    long countOrdersFromDate(LocalDateTime date);

    @Query("SELECT SUM(r.totalAmount) FROM RentalOrder r WHERE r.paymentStatus = 'PAID'")
    Double getTotalRevenue();

    @Query("SELECT SUM(r.totalAmount) FROM RentalOrder r WHERE r.paymentStatus = 'PAID' AND r.createdDate >= ?1")
    Double getRevenueFromDate(LocalDateTime date);

    // ✅ NEW: Find all APPROVED bookings for an equipment (used in availability
    // check)
    List<RentalOrder> findByEquipmentIdAndApprovalStatus(Long equipmentId, ApprovalStatus status);

    // 🔥 NEW: Active rentals for a user (end date >= today AND approved)
    @Query("SELECT r FROM RentalOrder r JOIN FETCH r.equipment " +
            "WHERE r.renter = :user AND r.approvalStatus = 'APPROVED' AND r.endDate >= CURRENT_DATE")
    List<RentalOrder> findActiveRentalsForUser(@Param("user") User user);

}
