package com.farm.equipmentrental.controller;

import com.farm.equipmentrental.dto.EquipmentDTO;
import com.farm.equipmentrental.entity.Equipment;
import com.farm.equipmentrental.entity.RentalOrder;
import com.farm.equipmentrental.entity.TransactionLog;
import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.service.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final Logger logger = LoggerFactory.getLogger(AdminController.class);

    @Autowired
    private EquipmentService equipmentService;

    @Autowired
    private RentalOrderService rentalOrderService; // ✅ use RentalOrder instead of RentalRequest

    @Autowired
    private UserService userService;

    @Autowired
    private TransactionLogService transactionLogService;

    @Autowired(required = false)
    private NotificationService notificationService;

    // ================= DASHBOARD =================
    @GetMapping("/dashboard")
    public String dashboard(Model model, Principal principal) {
        if (principal == null || principal.getName() == null) {
            return "redirect:/login";
        }

        User admin = userService.findByUsername(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin not found"));

        int totalUsers = 0;
        int totalEquipment = 0;
        long pendingEquipmentApprovals = 0L;
        long pendingRentalApprovals = 0L;
        double totalRevenue = 0.0;
        double monthlyRevenue = 0.0;
        long totalOrders = 0L;
        long monthlyOrders = 0L;
        List<Equipment> recentEquipmentSubmissions = Collections.emptyList();
        List<RentalOrder> recentRentalRequests = Collections.emptyList();

        try {
            totalUsers = Math.max(0, userService.findAllUsers().size() - 1);
        } catch (Exception e) {
            logger.warn("Could not compute totalUsers", e);
        }

        try {
            totalEquipment = equipmentService.findAllAvailableEquipment().size();
        } catch (Exception e) {
            logger.warn("Could not compute totalEquipment", e);
        }

        try {
            pendingEquipmentApprovals = equipmentService.countPendingEquipment();
        } catch (Exception e) {
            logger.warn("Could not compute pendingEquipmentApprovals", e);
        }

        try {
            pendingRentalApprovals = rentalOrderService.countPendingRentalOrders();
        } catch (Exception e) {
            logger.warn("Could not compute pendingRentalApprovals", e);
        }

        try {
            totalRevenue = rentalOrderService.getTotalRevenue();
            monthlyRevenue = rentalOrderService.getRevenueThisMonth();
            totalOrders = rentalOrderService.getTotalOrders();
            monthlyOrders = rentalOrderService.getOrdersThisMonth();
        } catch (Exception e) {
            logger.warn("Could not compute revenue/orders", e);
        }

        try {
            recentEquipmentSubmissions = equipmentService.findPendingEquipment();
        } catch (Exception e) {
            logger.warn("Could not fetch recentEquipmentSubmissions", e);
        }

        try {
            recentRentalRequests = rentalOrderService.getPendingRentalOrders();
        } catch (Exception e) {
            logger.warn("Could not fetch recentRentalRequests", e);
        }

        model.addAttribute("admin", admin);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalEquipment", totalEquipment);
        model.addAttribute("pendingEquipmentApprovals", pendingEquipmentApprovals);
        model.addAttribute("pendingRentalApprovals", pendingRentalApprovals);
        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("monthlyRevenue", monthlyRevenue);
        model.addAttribute("totalOrders", totalOrders);
        model.addAttribute("monthlyOrders", monthlyOrders);
        model.addAttribute("recentEquipmentSubmissions", recentEquipmentSubmissions);
        model.addAttribute("recentRentalRequests",
                recentRentalRequests != null ? recentRentalRequests : Collections.emptyList());
        model.addAttribute("currentTime",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM dd, yyyy - HH:mm")));

        try {
            model.addAttribute("pendingEquipment", equipmentService.findPendingEquipment());
        } catch (Exception e) {
            model.addAttribute("pendingEquipment", Collections.emptyList());
            logger.info("pendingEquipment set to empty (equipmentService call failed)", e);
        }

        return "admin/dashboard";
    }

    // ================= EQUIPMENT APPROVALS =================
    @GetMapping("/equipment-approvals")
    public String equipmentApprovals(Model model) {
        try {
            List<Equipment> pending = equipmentService.findPendingEquipment();
            model.addAttribute("pending", pending == null ? Collections.emptyList() : pending);
            model.addAttribute("pendingEquipmentApprovals", 0L);
        } catch (Exception e) {
            logger.warn("Could not load equipment approvals", e);
            model.addAttribute("pending", Collections.emptyList());
            model.addAttribute("pendingEquipmentApprovals", 0L);
        }
        return "admin/equipment-requests";
    }

    @PostMapping("/equipment-approvals/{equipmentId}/approve")
    public String approveEquipment(@PathVariable Long equipmentId,
            @RequestParam("depositAmount") BigDecimal depositAmount,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (userDetails == null) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "You must be logged in as admin to perform this action.");
            return "redirect:/login";
        }
        try {
            User admin = userService.findByUsername(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("Admin not found"));

            equipmentService.approveEquipment(equipmentId, admin, depositAmount);

            redirectAttributes.addFlashAttribute("successMessage",
                    "Equipment approved successfully with deposit ₹" + depositAmount + "!");
        } catch (Exception e) {
            logger.error("Failed to approve equipment id=" + equipmentId, e);
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Failed to approve equipment: " + e.getMessage());
        }
        return "redirect:/admin/equipment-approvals";
    }

    @PostMapping("/equipment-approvals/{equipmentId}/reject")
    public String rejectEquipment(@PathVariable Long equipmentId,
            @RequestParam(required = false, defaultValue = "No reason provided") String reason,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (userDetails == null) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "You must be logged in as admin to perform this action.");
            return "redirect:/login";
        }
        try {
            User admin = userService.findByUsername(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("Admin not found"));

            equipmentService.rejectEquipment(equipmentId, reason, admin);
            redirectAttributes.addFlashAttribute("successMessage", "Equipment rejected successfully!");
        } catch (Exception e) {
            logger.error("Failed to reject equipment id=" + equipmentId, e);
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to reject equipment: " + e.getMessage());
        }
        return "redirect:/admin/equipment-approvals";
    }

    // ================= RENTAL APPROVALS =================
    @GetMapping("/rental-approvals")
    public String rentalApprovals(Model model) {
        try {
            List<RentalOrder> pendingRentals = rentalOrderService.getPendingRentalOrders();
            model.addAttribute("pendingRentals", pendingRentals == null ? Collections.emptyList() : pendingRentals);
            model.addAttribute("pendingRentalApprovals", 0L);
        } catch (Exception e) {
            logger.warn("Could not load rental approvals", e);
            model.addAttribute("pendingRentals", Collections.emptyList());
            model.addAttribute("pendingRentalApprovals", 0L);
        }
        return "admin/rental-approvals";
    }

    @PostMapping("/rental-approvals/{orderId}/approve")
    public String approveRental(@PathVariable Long orderId,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (userDetails == null) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "You must be logged in as admin to perform this action.");
            return "redirect:/login";
        }
        try {
            User admin = userService.findByUsername(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("Admin not found"));

            rentalOrderService.approveRentalOrder(orderId, admin);
            redirectAttributes.addFlashAttribute("successMessage", "Rental order approved successfully!");
        } catch (Exception e) {
            logger.error("Failed to approve rental order id=" + orderId, e);
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to approve rental: " + e.getMessage());
        }
        return "redirect:/admin/rental-approvals";
    }

    @PostMapping("/rental-approvals/{orderId}/reject")
    public String rejectRental(@PathVariable Long orderId,
            @RequestParam(required = false, defaultValue = "No reason provided") String reason,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (userDetails == null) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "You must be logged in as admin to perform this action.");
            return "redirect:/login";
        }
        try {
            User admin = userService.findByUsername(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("Admin not found"));

            rentalOrderService.rejectRentalOrder(orderId, reason, admin);
            redirectAttributes.addFlashAttribute("successMessage", "Rental order rejected successfully!");
        } catch (Exception e) {
            logger.error("Failed to reject rental order id=" + orderId, e);
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to reject rental: " + e.getMessage());
        }
        return "redirect:/admin/rental-approvals";
    }

    // ================= LOGS & USERS =================

    // Transaction logs listing (paginated)
    @GetMapping("/logs")
    public String transactionLogs(@RequestParam(defaultValue = "0") int page, Model model) {
        try {
            Page<TransactionLog> logs = transactionLogService.getAllTransactions(PageRequest.of(page, 20));
            model.addAttribute("logs", logs);
        } catch (Exception e) {
            logger.warn("Could not load transaction logs", e);
            model.addAttribute("logs", Page.empty());
        }
        return "admin/logs";
    }

    @GetMapping("/users")
    public String users(Model model) {
        try {
            List<User> allUsers = userService.findAllUsers();
            model.addAttribute("users", allUsers == null ? Collections.emptyList() : allUsers);
        } catch (Exception e) {
            logger.warn("Could not load users", e);
            model.addAttribute("users", Collections.emptyList());
        }
        return "admin/users";
    }

    // Delete a user (admin action)
    @PostMapping("/users/{id}/delete")
    public String deleteUser(@PathVariable("id") Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (userDetails == null) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "You must be logged in as admin to perform this action.");
            return "redirect:/login";
        }
        try {
            User admin = userService.findByUsername(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("Admin not found"));

            userService.deleteById(id, admin);

            redirectAttributes.addFlashAttribute("successMessage", "User deleted successfully.");
        } catch (Exception e) {
            logger.error("Failed to delete user id=" + id, e);
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to delete user: " + e.getMessage());
        }
        return "redirect:/admin/users";
    }

    // ================= EQUIPMENT LIST & DELETE =================
    @GetMapping("/equipment")
    public String equipmentList(Model model) {
        try {
            // Use available-equipment listing for admin overview; if you prefer
            // findAllEquipment(), replace the call after adding that service method.
            List<Equipment> equipmentList = equipmentService.findAllAvailableEquipment();
            model.addAttribute("equipmentList", equipmentList == null ? Collections.emptyList() : equipmentList);
        } catch (Exception e) {
            logger.warn("Could not load equipment list", e);
            model.addAttribute("equipmentList", Collections.emptyList());
        }
        return "admin/equipment";
    }

    @PostMapping("/equipment/{id}/delete")
    public String deleteEquipment(@PathVariable("id") Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        if (userDetails == null) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "You must be logged in as admin to perform this action.");
            return "redirect:/login";
        }
        try {
            User admin = userService.findByUsername(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("Admin not found"));

            equipmentService.deleteById(id, admin);

            redirectAttributes.addFlashAttribute("successMessage", "Equipment deleted successfully.");
        } catch (Exception e) {
            logger.error("Failed to delete equipment id=" + id, e);
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to delete equipment: " + e.getMessage());
        }
        return "redirect:/admin/equipment";
    }

    // ================= ORDERS LIST =================
    @GetMapping("/orders")
    public String ordersList(Model model) {
        try {
            // Load ALL orders for admin view (replace with filtered query if you want)
            List<RentalOrder> orders = rentalOrderService.findAllOrders();
            model.addAttribute("orders", orders == null ? Collections.emptyList() : orders);
        } catch (Exception e) {
            logger.warn("Could not load orders list", e);
            model.addAttribute("orders", Collections.emptyList());
        }
        return "admin/orders";
    }

    @GetMapping("/revenue")
    public String revenue(Model model) {
        try {
            Double totalRevenue = rentalOrderService.getTotalRevenue();
            Double monthlyRevenue = rentalOrderService.getRevenueThisMonth();

            // Build list of paid orders for details
            List<RentalOrder> paidOrders = rentalOrderService.findAllOrders()
                    .stream()
                    .filter(o -> o.getPaymentStatus() != null && o.getPaymentStatus().equalsIgnoreCase("PAID"))
                    .collect(Collectors.toList());

            model.addAttribute("totalRevenue", totalRevenue != null ? totalRevenue : 0.0);
            model.addAttribute("monthlyRevenue", monthlyRevenue != null ? monthlyRevenue : 0.0);
            model.addAttribute("paidOrders", paidOrders != null ? paidOrders : Collections.emptyList());
        } catch (Exception e) {
            logger.warn("Could not load revenue view", e);
            model.addAttribute("totalRevenue", 0.0);
            model.addAttribute("monthlyRevenue", 0.0);
            model.addAttribute("paidOrders", Collections.emptyList());
        }
        return "admin/revenue";
    }

}
