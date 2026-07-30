package com.farm.equipmentrental.service;

import com.farm.equipmentrental.entity.RentalOrder;
import com.farm.equipmentrental.enums.NotificationType;
import com.farm.equipmentrental.enums.TransactionType;
import com.farm.equipmentrental.repository.RentalOrderRepository;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional
public class RentalPaymentService {

    @Value("${razorpay.key.id:dummy_key}")
    private String razorpayKeyId;

    @Value("${razorpay.key.secret:dummy_secret}")
    private String razorpayKeySecret;

    @Autowired
    private RentalOrderRepository rentalOrderRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private TransactionLogService transactionLogService;

    /**
     * Create a Razorpay order for the rental order
     */
    public String createRazorpayOrder(Long rentalOrderId) throws Exception {
        RentalOrder rentalOrder = rentalOrderRepository.findById(rentalOrderId)
                .orElseThrow(() -> new RuntimeException("Rental order not found"));

        try {
            RazorpayClient razorpayClient = new RazorpayClient(razorpayKeyId, razorpayKeySecret);

            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", rentalOrder.getTotalAmount()
                    .multiply(java.math.BigDecimal.valueOf(100)).intValue()); // Convert to paise
            orderRequest.put("currency", "INR");
            orderRequest.put("payment_capture", 1);

            Order order = razorpayClient.orders.create(orderRequest);

            // Save Razorpay order id in DB
            rentalOrder.setRazorpayOrderId(order.get("id"));
            rentalOrderRepository.save(rentalOrder);

            return order.get("id"); // ✅ return only ID, not full JSON string
        } catch (Exception e) {
            // Mock for demo/testing if Razorpay keys not configured
            if ("dummy_key".equals(razorpayKeyId)) {
                return createMockOrder(rentalOrder);
            }
            throw e;
        }
    }

    private String createMockOrder(RentalOrder rentalOrder) {
        String mockOrderId = "order_mock_" + System.currentTimeMillis();
        rentalOrder.setRazorpayOrderId(mockOrderId);
        rentalOrderRepository.save(rentalOrder);

        return mockOrderId;
    }

    /**
     * Update payment status after success/failure
     */
    public void updatePaymentStatus(String razorpayOrderId, String paymentId, String status) {
        Optional<RentalOrder> orderOpt = rentalOrderRepository.findByRazorpayOrderId(razorpayOrderId);

        RentalOrder order;

        if (orderOpt.isPresent()) {
            order = orderOpt.get();
        } else {
            // ✅ If not found by Razorpay ID (simulate mode), try fallback
            try {
                Long orderDbId = extractOrderIdFromSimulated(razorpayOrderId);
                order = rentalOrderRepository.findById(orderDbId)
                        .orElseThrow(() -> new RuntimeException("Rental order not found for simulated ID"));
            } catch (Exception ex) {
                throw new RuntimeException("Could not resolve order for payment update: " + razorpayOrderId);
            }
        }

        // ✅ Update status
        order.setRazorpayPaymentId(paymentId);
        order.setPaymentStatus(status);
        rentalOrderRepository.save(order);

        // ✅ Notifications & logs
        if ("PAID".equalsIgnoreCase(status)) {
            // Notify renter
            notificationService.createNotification(
                    order.getRenter(),
                    "✅ Payment successful! Your rental for " + order.getEquipment().getName() + " is confirmed.",
                    NotificationType.PAYMENT_SUCCESS);

            // Notify owner
            notificationService.createNotification(
                    order.getEquipment().getOwner(),
                    "💰 Payment received for rental of your equipment: " + order.getEquipment().getName(),
                    NotificationType.PAYMENT_SUCCESS);

            // Log transaction
            transactionLogService.logTransaction(
                    order.getRenter(),
                    TransactionType.PAYMENT_SUCCESS,
                    "Payment successful for rental order: " + order.getId());
        } else if ("FAILED".equalsIgnoreCase(status)) {
            // Notify renter
            notificationService.createNotification(
                    order.getRenter(),
                    "⚠ Payment failed for rental of " + order.getEquipment().getName() + ". Please try again.",
                    NotificationType.PAYMENT_FAILED);

            // Log transaction
            transactionLogService.logTransaction(
                    order.getRenter(),
                    TransactionType.PAYMENT_FAILED,
                    "Payment failed for rental order: " + order.getId());
        }
    }

    /**
     * Extract numeric orderId from simulated ID like SIMULATED_ORDER_123
     */
    private Long extractOrderIdFromSimulated(String simulatedOrderId) {
        if (simulatedOrderId != null && simulatedOrderId.contains("_")) {
            String[] parts = simulatedOrderId.split("_");
            return Long.parseLong(parts[parts.length - 1]); // last segment is numeric orderId
        }
        throw new IllegalArgumentException("Invalid simulated orderId: " + simulatedOrderId);
    }
}
