package com.farm.equipmentrental.repository;

import com.farm.equipmentrental.entity.Equipment;
import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.enums.ApprovalStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EquipmentRepository extends JpaRepository<Equipment, Long> {

    @Query("SELECT e FROM Equipment e WHERE e.approvalStatus = 'APPROVED' AND e.isAvailable = true ORDER BY e.createdDate DESC")
    List<Equipment> findAvailableApprovedEquipment();

    @Query("SELECT e FROM Equipment e WHERE e.approvalStatus = 'APPROVED' AND e.isAvailable = true AND e.category = :category ORDER BY e.createdDate DESC")
    List<Equipment> findAvailableEquipmentByCategory(@Param("category") String category);

    List<Equipment> findByOwner(User owner);

    List<Equipment> findByApprovalStatus(ApprovalStatus status);

    Page<Equipment> findByApprovalStatus(ApprovalStatus status, Pageable pageable);

    @Query("""
            SELECT e FROM Equipment e
            WHERE e.approvalStatus = 'APPROVED'
              AND e.isAvailable = true
              AND (
                  LOWER(e.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                  OR LOWER(e.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
                  OR LOWER(e.category) LIKE LOWER(CONCAT('%', :keyword, '%'))
                  OR LOWER(e.brand) LIKE LOWER(CONCAT('%', :keyword, '%'))
                  OR LOWER(e.location) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            ORDER BY e.createdDate DESC
            """)
    List<Equipment> searchAvailableEquipment(@Param("keyword") String keyword);

    @Query("SELECT e FROM Equipment e JOIN FETCH e.owner WHERE e.approvalStatus = :status")
    List<Equipment> findByApprovalStatusWithOwner(@Param("status") ApprovalStatus status);

    @Query("SELECT e FROM Equipment e JOIN FETCH e.owner WHERE e.id = :id")
    Optional<Equipment> findByIdWithOwner(@Param("id") Long id);

    long countByApprovalStatus(ApprovalStatus status);
}
