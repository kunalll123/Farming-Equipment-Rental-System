package com.farm.equipmentrental.controller;

import com.farm.equipmentrental.config.RazorpayConfig;
import com.farm.equipmentrental.dto.EquipmentDTO;
import com.farm.equipmentrental.entity.Equipment;
import com.farm.equipmentrental.entity.RentalOrder;
import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.service.*;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;
    @Autowired
    private EquipmentService equipmentService;
    @Autowired
    private RentalOrderService rentalOrderService;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private RentalPaymentService rentalPaymentService;
    @Autowired
    private BankDetailsService bankDetailsService;
    @Autowired
    private RazorpayConfig razorpayConfig;
    @Autowired
    private EarningService earningService;

    // ================= DASHBOARD =================
    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User user = userService.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Equipment> userEquipment = equipmentService.findEquipmentByOwner(user);
        List<RentalOrder> userRentalOrders = rentalOrderService.getUserRentalOrders(user);
        List<RentalOrder> equipmentRentalRequests = rentalOrderService.getOwnerRentalRequests(user);
        long unreadNotifications = notificationService.getUnreadCount(user);

        model.addAttribute("user", user);
        model.addAttribute("userEquipment", userEquipment);
        model.addAttribute("userRentalOrders", userRentalOrders);
        model.addAttribute("equipmentRentalRequests", equipmentRentalRequests);
        model.addAttribute("unreadCount", unreadNotifications);
        model.addAttribute("totalEquipment", userEquipment.size());

        return "user/dashboard";
    }

    // ================= PROFILE =================
    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User user = userService.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));
        model.addAttribute("user", user);
        return "user/profile";
    }

    // ================= ADD EQUIPMENT =================
    @GetMapping("/add-equipment")
    public String showAddEquipmentForm(Model model) {
        model.addAttribute("equipment", new EquipmentDTO(null, null, null, null, null, null,
                null, null, null, null, null, false, null, null, null));
        return "user/add-equipment";
    }

    @PostMapping("/add-equipment")
    public String addEquipment(@Valid @ModelAttribute("equipment") EquipmentDTO equipmentDTO,
            BindingResult bindingResult,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes,
            Model model) {

        if (bindingResult.hasErrors()) {
            return "user/add-equipment";
        }

        try {
            User user = userService.findByUsername(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            equipmentService.saveEquipment(equipmentDTO, user);

            redirectAttributes.addFlashAttribute("successMessage",
                    "✅ Equipment added successfully! It will be available for rent after admin approval.");
            return "redirect:/user/dashboard";

        } catch (Exception e) {
            model.addAttribute("errorMessage", "Failed to add equipment: " + e.getMessage());
            return "user/add-equipment";
        }
    }

    // ================= BOOK EQUIPMENT =================
    @PostMapping("/rent-equipment/{equipmentId}")
    public String rentEquipment(@PathVariable Long equipmentId,
            @RequestParam("startDate") String start,
            @RequestParam("endDate") String end,
            @RequestParam(value = "notes", required = false) String notes,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {
            User renter = userService.findByUsername(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            Equipment equipment = equipmentService.findById(equipmentId)
                    .orElseThrow(() -> new RuntimeException("Equipment not found"));

            LocalDate startDate = LocalDate.parse(start);
            LocalDate endDate = LocalDate.parse(end);

            // ✅ Check availability
            boolean available = rentalOrderService.isEquipmentAvailable(equipmentId, startDate, endDate);
            if (!available) {
                redirectAttributes.addFlashAttribute("errorMessage",
                        "❌ This equipment is already booked for the selected period. Please select another date range or similar equipment.");
                return "redirect:/equipment/" + equipmentId;
            }

            rentalOrderService.createRentalOrder(equipment, renter, startDate, endDate, notes);

            redirectAttributes.addFlashAttribute("successMessage",
                    "✅ Rental request sent successfully! Please wait for admin approval.");
            return "redirect:/user/dashboard";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to book equipment: " + e.getMessage());
            return "redirect:/equipment/" + equipmentId;
        }
    }

    // ================= RENTAL ORDER DETAILS =================
    @GetMapping("/rental-order/{orderId}")
    public String viewRentalOrder(@PathVariable Long orderId,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {
        User user = userService.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        RentalOrder order = rentalOrderService.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Rental order not found"));

        if (!order.getRenter().getId().equals(user.getId())) {
            throw new RuntimeException("Unauthorized access");
        }

        model.addAttribute("order", order);
        model.addAttribute("user", user);
        return "user/rental-order-details";
    }

    // ================= PAYMENT FLOW =================
    @GetMapping("/pay-rental/{orderId}")
    public String showPaymentPage(@PathVariable Long orderId,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            User user = userService.findByUsername(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            RentalOrder order = rentalOrderService.findById(orderId)
                    .orElseThrow(() -> new RuntimeException("Rental order not found"));

            if (!order.getRenter().getId().equals(user.getId())) {
                throw new RuntimeException("Unauthorized access");
            }

            if (!bankDetailsService.hasBankDetails(user)) {
                redirectAttributes.addFlashAttribute("errorMessage",
                        "⚠ Please add your bank/UPI details before making a payment.");
                return "redirect:/user/bank-details";
            }

            if (!"APPROVED".equals(order.getApprovalStatus().name())) {
                redirectAttributes.addFlashAttribute("errorMessage",
                        "Rental order is not yet approved for payment.");
                return "redirect:/user/rental-order/" + orderId;
            }

            if ("PAID".equals(order.getPaymentStatus())) {
                redirectAttributes.addFlashAttribute("errorMessage",
                        "Payment already completed for this order.");
                return "redirect:/user/rental-order/" + orderId;
            }

            // ✅ Create Razorpay order
            String razorpayOrderId = rentalPaymentService.createRazorpayOrder(orderId);

            model.addAttribute("order", order);
            model.addAttribute("razorpayOrderId", razorpayOrderId);
            model.addAttribute("razorpayKey", razorpayConfig.getRazorpayKeyId());
            model.addAttribute("amountInPaise",
                    order.getTotalAmount().multiply(BigDecimal.valueOf(100)).longValue());
            model.addAttribute("user", user);

            return "user/payment";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Failed to initiate payment: " + e.getMessage());
            return "redirect:/user/rental-order/" + orderId;
        }
    }

    @PostMapping("/payment-success")
    @ResponseBody
    public String paymentSuccess(@RequestBody Map<String, String> paymentResponse,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            String razorpayOrderId = paymentResponse.get("razorpay_order_id");
            String paymentId = paymentResponse.get("razorpay_payment_id");

            rentalPaymentService.updatePaymentStatus(razorpayOrderId, paymentId, "PAID");
            return "SUCCESS";
        } catch (Exception e) {
            return "FAILURE";
        }
    }

    @PostMapping("/payment-failure")
    @ResponseBody
    public String paymentFailure(@RequestBody Map<String, String> paymentResponse,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            String razorpayOrderId = paymentResponse.get("razorpay_order_id");
            String paymentId = paymentResponse.get("razorpay_payment_id");

            rentalPaymentService.updatePaymentStatus(razorpayOrderId, paymentId, "FAILED");
            return "FAILED";
        } catch (Exception e) {
            return "FAILED";
        }
    }

    // ================= PAYMENT RESULT PAGES =================
    @GetMapping("/payment-success-page")
    public String paymentSuccessPage() {
        return "user/payment-success";
    }

    @GetMapping("/payment-failure-page")
    public String paymentFailurePage() {
        return "user/payment-failure";
    }

    // ================= SIMULATED ENDPOINTS =================
    @GetMapping("/simulate-success/{orderId}")
    public String simulateSuccess(@PathVariable Long orderId) {
        rentalPaymentService.updatePaymentStatus("SIMULATED_ORDER_" + orderId, "SIMULATED_PAY_" + orderId, "PAID");
        return "redirect:/user/payment-success-page";
    }

    @GetMapping("/simulate-failure/{orderId}")
    public String simulateFailure(@PathVariable Long orderId) {
        rentalPaymentService.updatePaymentStatus("SIMULATED_ORDER_" + orderId, "SIMULATED_PAY_" + orderId, "FAILED");
        return "redirect:/user/payment-failure-page";
    }

    // ================= CHECK AVAILABILITY (AJAX) =================
    @GetMapping("/check-availability/{equipmentId}")
    @ResponseBody
    public boolean checkAvailability(@PathVariable Long equipmentId,
            @RequestParam("start") String start,
            @RequestParam("end") String end) {
        LocalDate startDate = LocalDate.parse(start);
        LocalDate endDate = LocalDate.parse(end);
        return rentalOrderService.isEquipmentAvailable(equipmentId, startDate, endDate);
    }

    // ================= PROFILE IMAGE UPLOAD =================
    @PostMapping("/uploadProfileImage")
    public String uploadProfileImage(@RequestParam("image") MultipartFile imageFile,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        try {

            if (imageFile.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Please select an image file.");
                return "redirect:/user/profile";
            }

            // Get logged-in user
            User user = userService.findByUsername(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Create directory if not exists
            String uploadDir = "uploads/profile/";
            File dir = new File(uploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // Save file
            String fileName = System.currentTimeMillis() + "_" + imageFile.getOriginalFilename();
            Path filePath = Paths.get(uploadDir, fileName);

            Files.copy(imageFile.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            // 🔥 Add this line — THIS IS WHERE YOU ADD setProfileImage()
            user.setProfileImage("/uploads/profile/" + fileName);

            // save in DB
            userService.saveUser(user);

            redirectAttributes.addFlashAttribute("successMessage", "Profile image updated successfully!");

        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to upload image.");
        }

        return "redirect:/user/profile";
    }

    @GetMapping("/edit-profile")
    public String showEditProfile(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User user = userService.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute("user", user);
        return "user/edit-profile";
    }

    @PostMapping("/update-profile")
    public String updateProfile(@AuthenticationPrincipal UserDetails userDetails,
            @RequestParam String username,
            @RequestParam String email,
            @RequestParam String phone,
            RedirectAttributes redirectAttributes) {

        User user = userService.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setUsername(username);
        user.setEmail(email);
        user.setPhone(phone);

        userService.saveUser(user);

        redirectAttributes.addFlashAttribute("successMessage", "Profile updated successfully!");

        return "redirect:/user/profile";
    }

    /**
     * @GetMapping("/my-equipment")
     * public String viewMyEquipment(@AuthenticationPrincipal UserDetails
     * userDetails, Model model) {
     * User user =
     * userService.findByUsername(userDetails.getUsername()).orElseThrow();
     * model.addAttribute("equipmentList",
     * equipmentService.getEquipmentByUser(user));
     * return "user/my-equipment";
     * }
     * 
     * @GetMapping("/active-rentals")
     * public String viewActiveRentals(@AuthenticationPrincipal UserDetails
     * userDetails, Model model) {
     * User user =
     * userService.findByUsername(userDetails.getUsername()).orElseThrow();
     * model.addAttribute("activeRentals",
     * rentalOrderService.getActiveRentalsForUser(user));
     * return "user/active-rentals";
     * }
     * 
     * @GetMapping("/earnings")
     * public String viewEarnings(@AuthenticationPrincipal UserDetails userDetails,
     * Model model) {
     * User user =
     * userService.findByUsername(userDetails.getUsername()).orElseThrow();
     * model.addAttribute("earnings", earningService.getTotalEarningsForUser(user));
     * return "user/earnings";
     * }
     **/

}
