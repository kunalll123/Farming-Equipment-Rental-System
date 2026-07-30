package com.farm.equipmentrental.controller;

import com.farm.equipmentrental.entity.Equipment;
import com.farm.equipmentrental.service.EquipmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@Controller
public class HomeController {

    @Autowired
    private EquipmentService equipmentService;

    @GetMapping("/")
    public String home(@RequestParam(value = "category", required = false, defaultValue = "all") String category,
            @RequestParam(value = "search", required = false) String search,
            Model model) {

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

        return "index";
    }

    // ✅ Fixed to fetch owner eagerly
    @GetMapping("/equipment/{id}")
    public String equipmentDetail(@PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {
        if (userDetails == null) {
            return "redirect:/login";
        }

        Equipment equipment = equipmentService.findByIdWithOwner(id)
                .orElseThrow(() -> new RuntimeException("Equipment not found"));

        model.addAttribute("equipment", equipment);
        return "equipment-detail";
    }

    @GetMapping("/about")
    public String about() {
        return "about";
    }

    @GetMapping("/dashboard")
    public String dashboard() {
        return "redirect:/user/dashboard";
    }
}
