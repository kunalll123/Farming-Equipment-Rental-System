package com.farm.equipmentrental.controller;

import com.farm.equipmentrental.entity.Equipment;
import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.enums.ApprovalStatus;
import com.farm.equipmentrental.repository.EquipmentRepository;
import com.farm.equipmentrental.repository.UserRepository;
import com.farm.equipmentrental.storage.FileStorageService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/user")
public class UserEquipmentController {

    private final EquipmentRepository equipmentRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;

    public UserEquipmentController(EquipmentRepository equipmentRepository,
            UserRepository userRepository,
            FileStorageService fileStorageService) {
        this.equipmentRepository = equipmentRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/give-on-rent")
    public String showGiveOnRentForm(Model model) {
        model.addAttribute("equipment", new Equipment());
        return "user/give-on-rent";
    }

    @PostMapping("/give-on-rent")
    public String submitGiveOnRent(@ModelAttribute Equipment equipment,
            @RequestParam(name = "imageFile", required = false) MultipartFile imageFile,
            Principal principal,
            Model model) {

        User owner = userRepository.findByUsername(principal.getName())
                .or(() -> userRepository.findByEmail(principal.getName()))
                .orElseThrow(() -> new IllegalStateException("Logged-in user not found"));

        // save image once
        String imagePath = fileStorageService.save(imageFile);
        if (StringUtils.hasText(imagePath)) {
            equipment.setImagePath(imagePath);
        }

        // set defaults
        equipment.setOwner(owner);
        equipment.setApprovalStatus(ApprovalStatus.PENDING);
        equipment.setAvailable(false);
        if (equipment.getCreatedDate() == null)
            equipment.setCreatedDate(LocalDateTime.now());

        equipmentRepository.save(equipment);
        System.out.println("Equipment saved with ID: " + equipment.getId());

        // redirect back to dashboard with success
        return "redirect:/user/dashboard?success=equipment_submitted";
    }
}
