package com.farm.equipmentrental.service;

import com.farm.equipmentrental.dto.EquipmentDTO;
import com.farm.equipmentrental.entity.Equipment;
import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.enums.ApprovalStatus;
import com.farm.equipmentrental.enums.NotificationType;
import com.farm.equipmentrental.enums.TransactionType;
import com.farm.equipmentrental.repository.EquipmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class EquipmentService {

    @Autowired
    private EquipmentRepository equipmentRepository;

    @Autowired(required = false)
    private NotificationService notificationService;

    @Autowired
    private TransactionLogService transactionLogService;

    public List<Equipment> findAllAvailableEquipment() {
        return equipmentRepository.findAvailableApprovedEquipment();
    }

    public List<Equipment> findEquipmentByCategory(String category) {
        if (category == null || category.isEmpty() || category.equals("all")) {
            return findAllAvailableEquipment();
        }
        return equipmentRepository.findAvailableEquipmentByCategory(category);
    }

    public List<Equipment> findEquipmentByOwner(User owner) {
        return equipmentRepository.findByOwner(owner);
    }

    public Optional<Equipment> findById(Long id) {
        return equipmentRepository.findById(id);
    }

    /**
     * Saves a new Equipment from a DTO.
     */
    public Equipment saveEquipment(EquipmentDTO equipmentDTO, User owner) {
        Equipment equipment = new Equipment();

        equipment.setName(equipmentDTO.getName());
        equipment.setDescription(equipmentDTO.getDescription());
        equipment.setCategory(equipmentDTO.getCategory());
        equipment.setDailyRentPrice(equipmentDTO.getDailyRentPrice());
        equipment.setImagePath(equipmentDTO.getImagePath());
        equipment.setEquipmentCondition(equipmentDTO.getEquipmentCondition());
        equipment.setBrand(equipmentDTO.getBrand());
        equipment.setYearOfManufacture(equipmentDTO.getYearOfManufacture());
        equipment.setLocation(equipmentDTO.getLocation());

        equipment.setOwner(owner);
        equipment.setApprovalStatus(ApprovalStatus.PENDING);
        equipment.setAvailable(false);

        Equipment savedEquipment = equipmentRepository.save(equipment);

        try {
            transactionLogService.logTransaction(
                    owner,
                    TransactionType.EQUIPMENT_UPLOADED,
                    "Equipment uploaded: " + savedEquipment.getName());
        } catch (Exception ex) {
            // ignore logging failure
        }

        return savedEquipment;
    }

    public Equipment approveEquipment(Long equipmentId, User admin, BigDecimal depositAmount) {
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new RuntimeException("Equipment not found"));

        equipment.setApprovalStatus(ApprovalStatus.APPROVED);
        equipment.setAvailable(true);
        equipment.setDepositAmount(depositAmount);

        Equipment savedEquipment = equipmentRepository.save(equipment);

        if (notificationService != null && equipment.getOwner() != null) {
            try {
                notificationService.createNotification(
                        equipment.getOwner(),
                        "Your equipment '" + equipment.getName() + "' has been approved ",
                        NotificationType.APPROVAL);
            } catch (Exception ex) {
            }
        }

        transactionLogService.logTransaction(
                admin,
                TransactionType.EQUIPMENT_APPROVED,
                "Equipment approved: " + equipment.getName() + " (Deposit: ₹" + depositAmount + ")");

        return savedEquipment;
    }

    public Equipment rejectEquipment(Long equipmentId, String reason, User admin) {
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new RuntimeException("Equipment not found"));

        equipment.setApprovalStatus(ApprovalStatus.REJECTED);
        equipment.setAvailable(false);

        Equipment savedEquipment = equipmentRepository.save(equipment);

        if (notificationService != null) {
            try {
                notificationService.createNotification(
                        equipment.getOwner(),
                        "Your equipment '" + equipment.getName() + "' has been rejected. Reason: " + reason,
                        NotificationType.REJECTION);
            } catch (Exception ex) {
            }
        }

        transactionLogService.logTransaction(
                admin,
                TransactionType.EQUIPMENT_REJECTED,
                "Equipment rejected: " + equipment.getName() + " - Reason: " + reason);

        return savedEquipment;
    }

    public List<Equipment> findPendingEquipment() {
        try {
            return equipmentRepository.findByApprovalStatusWithOwner(ApprovalStatus.PENDING);
        } catch (Exception e) {
            try {
                return equipmentRepository.findByApprovalStatus(ApprovalStatus.PENDING);
            } catch (Exception ex) {
                return Collections.emptyList();
            }
        }
    }

    public Page<Equipment> findPendingEquipment(Pageable pageable) {
        return equipmentRepository.findByApprovalStatus(ApprovalStatus.PENDING, pageable);
    }

    public List<Equipment> searchEquipment(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return findAllAvailableEquipment();
        }
        return equipmentRepository.searchAvailableEquipment(keyword.trim());
    }

    public long countPendingEquipment() {
        return equipmentRepository.countByApprovalStatus(ApprovalStatus.PENDING);
    }

    public Optional<Equipment> findByIdWithOwner(Long id) {
        return equipmentRepository.findByIdWithOwner(id);
    }

    public Equipment saveEquipment(Equipment equipment) {
        return equipmentRepository.save(equipment);
    }

    // ===========================================================
    // 🔥 NEW: DELETE EQUIPMENT (ADMIN ONLY)
    // ===========================================================

    /**
     * Delete equipment by ID (Admin Action)
     */
    public void deleteById(Long id, User performedBy) {
        Equipment equipment = equipmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Equipment not found with id " + id));

        equipmentRepository.deleteById(id);

        // Log equipment deletion
        transactionLogService.logTransaction(
                performedBy,
                TransactionType.EQUIPMENT_DELETED,
                "Deleted equipment: " + equipment.getName());
    }

    /**
     * Delete using Equipment object
     */
    public void deleteEquipment(Equipment equipment, User performedBy) {
        deleteById(equipment.getId(), performedBy);
    }

    // 🔥 NEW METHOD: Fetch Equipment Owned by Logged-in User
    public List<Equipment> getEquipmentByUser(User user) {
        return equipmentRepository.findByOwner(user);
    }

}
