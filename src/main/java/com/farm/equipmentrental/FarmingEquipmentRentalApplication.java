package com.farm.equipmentrental;

import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.enums.Role;
import com.farm.equipmentrental.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class FarmingEquipmentRentalApplication implements CommandLineRunner {

    @Autowired
    private UserService userService;

    public static void main(String[] args) {
        SpringApplication.run(FarmingEquipmentRentalApplication.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        // Create admin user if doesn't exist
        userService.createAdminIfNotExists();
        System.out.println("🚀 Farming Equipment Rental Application Started!");
        System.out.println("🌐 Access: http://localhost:8080");
        // System.out.println("👤 Admin Login: admin/admin123");
    }
}