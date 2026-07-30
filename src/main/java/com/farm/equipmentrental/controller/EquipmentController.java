package com.farm.equipmentrental.controller;

import com.farm.equipmentrental.entity.Equipment;
import com.farm.equipmentrental.entity.RentalOrder;
import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.service.EquipmentService;
import com.farm.equipmentrental.service.RentalOrderService;
import com.farm.equipmentrental.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Controller
@RequestMapping("/user")
public class EquipmentController {

    @Autowired
    private EquipmentService equipmentService;

    @Autowired
    private RentalOrderService rentalOrderService; // ✅ replaced RentalRequestService

    @Autowired
    private UserService userService;

    /**
     * Show Take on Rent page (list all available equipment)
     */
    @GetMapping("/take-on-rent")
    public String takeOnRent(@RequestParam(value = "category", required = false, defaultValue = "all") String category,
            @RequestParam(value = "search", required = false) String search,
            Model model,
            @AuthenticationPrincipal UserDetails userDetails) {

        if (userDetails == null) {
            return "redirect:/login"; // force login
        }

        List<Equipment> equipmentList;

        if (search != null && !search.trim().isEmpty()) {
            equipmentList = equipmentService.searchEquipment(search);
            model.addAttribute("searchKeyword", search);
        } else {
            equipmentList = equipmentService.findEquipmentByCategory(category);
        }

        List<String> categories = Arrays.asList("all", "Tractor", "Harvester", "Plow", "Seeder", "Sprayer", "Other");

        model.addAttribute("equipmentList", equipmentList);
        model.addAttribute("categories", categories);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("totalEquipment", equipmentList.size());

        return "user/take-on-rent"; // ✅ template inside user folder
    }

    /**
     * Equipment detail page (from cards)
     */
    @GetMapping("/equipment/{id}")
    public String equipmentDetail(@PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        Equipment equipment = equipmentService.findById(id)
                .orElseThrow(() -> new RuntimeException("Equipment not found"));

        model.addAttribute("equipment", equipment);
        return "equipment-detail"; // ✅ reuse detail template
    }

    /**
     * Handle booking form submission (Book Now)
     */
    // @PostMapping("/rent-equipment/{id}")
    // public String rentEquipment(@PathVariable Long id,
    // @RequestParam("startDate") String startDateStr,
    // @RequestParam("endDate") String endDateStr,
    // @RequestParam(value = "notes", required = false) String notes,
    // @AuthenticationPrincipal UserDetails userDetails,
    // Model model) {

    // if (userDetails == null) {
    // return "redirect:/login";
    // }

    // User renter = userService.findByUsername(userDetails.getUsername())
    // .orElseThrow(() -> new RuntimeException("User not found"));

    // Equipment equipment = equipmentService.findById(id)
    // .orElseThrow(() -> new RuntimeException("Equipment not found"));

    // try {
    // LocalDate startDate = LocalDate.parse(startDateStr);
    // LocalDate endDate = LocalDate.parse(endDateStr);

    // // ✅ Validate date range
    // if (endDate.isBefore(startDate)) {
    // model.addAttribute("errorMessage", "❌ End date cannot be before Start
    // date.");
    // model.addAttribute("equipment", equipment);
    // return "equipment-detail";
    // }

    // rentalOrderService.createRentalOrder(equipment, renter, startDate, endDate,
    // notes);
    // model.addAttribute("successMessage", "Rental request submitted successfully!
    // Waiting for approval.");
    // } catch (Exception e) {
    // model.addAttribute("errorMessage", e.getMessage());
    // }

    // model.addAttribute("equipment", equipment);
    // return "equipment-detail";
    // }

    /**
     * Show all rental orders for logged-in user
     */
    @GetMapping("/rental-requests")
    public String userRentalRequests(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        User renter = userService.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<RentalOrder> requests = rentalOrderService.getUserRentalOrders(renter);

        // ✅ Check if bank details exist
        boolean hasBankDetails = renter.getBankDetails() != null;

        model.addAttribute("requests", requests);
        model.addAttribute("hasBankDetails", hasBankDetails);

        return "user/rental-requests";
    }
}
