package com.farm.equipmentrental.controller;

import com.farm.equipmentrental.entity.BankDetails;
import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.service.BankDetailsService;
import com.farm.equipmentrental.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/user")
public class UserBankDetailsController {

    @Autowired
    private BankDetailsService bankDetailsService;

    @Autowired
    private UserService userService;

    // ✅ Show form
    @GetMapping("/bank-details")
    public String showBankDetailsForm(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(value = "redirectTo", required = false) String redirectTo,
            @RequestParam(value = "orderId", required = false) Long orderId,
            Model model) {

        if (userDetails == null)
            return "redirect:/login";

        User user = userService.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        BankDetails bankDetails = bankDetailsService.getBankDetailsByUser(user)
                .orElse(new BankDetails());

        model.addAttribute("bankDetails", bankDetails);
        model.addAttribute("message", "⚠ Please complete your bank details. This is required for payouts/refunds.");

        // Pass redirect info back to form
        model.addAttribute("redirectTo", redirectTo);
        model.addAttribute("orderId", orderId);

        return "user/bank-details-form";
    }

    // ✅ Save/Update
    @PostMapping("/bank-details")
    public String saveBankDetails(
            @AuthenticationPrincipal UserDetails userDetails,
            @ModelAttribute BankDetails bankDetails,
            @RequestParam(value = "redirectTo", required = false) String redirectTo,
            @RequestParam(value = "orderId", required = false) Long orderId,
            Model model) {

        if (userDetails == null)
            return "redirect:/login";

        User user = userService.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        bankDetailsService.saveBankDetails(user, bankDetails);

        // 🔥 If user came from dashboard
        if ("dashboard".equals(redirectTo)) {
            return "redirect:/user/dashboard?successMessage=Bank details updated successfully!";
        }

        // ✅ Redirect back to pay-rental if user came from there
        if ("pay".equals(redirectTo) && orderId != null) {
            return "redirect:/user/pay-rental/" + orderId;
        }

        model.addAttribute("successMessage", "✅ Bank details saved successfully!");
        return "redirect:/user/rental-requests";
    }
}
