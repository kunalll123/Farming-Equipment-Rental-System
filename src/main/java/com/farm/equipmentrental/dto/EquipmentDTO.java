package com.farm.equipmentrental.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class EquipmentDTO {

    private Long id;

    private String capacity;
    private String cropsSuitable;
    private String season;

    @NotBlank(message = "Equipment name is required")
    @Size(max = 100, message = "Equipment name must not exceed 100 characters")
    private String name;

    @NotBlank(message = "Description is required")
    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @NotBlank(message = "Category is required")
    private String category;

    @NotBlank(message = "Condition is required")
    private String equipmentCondition;

    @NotBlank(message = "Brand is required")
    private String brand;

    @NotNull(message = "Year of manufacture is required")
    private Integer yearOfManufacture;

    @NotBlank(message = "Location is required")
    private String location;

    @NotNull(message = "Daily rent price is required")
    @DecimalMin(value = "0.01", message = "Daily rent price must be greater than 0")
    private BigDecimal dailyRentPrice;

    private boolean isAvailable = true;

    /**
     * Path to uploaded file, e.g. "/uploads/uuid.jpg".
     * This replaces the old imageUrl field name to match Equipment.imagePath.
     */
    private String imagePath;

    private String approvalStatus;
    private String ownerName;

    // No-args constructor
    public EquipmentDTO() {
    }

    // All-args constructor
    public EquipmentDTO(Long id, String name, String description, String detailedDescription, String specifications,
            String category, String equipmentCondition, String brand, Integer yearOfManufacture,
            String location, BigDecimal dailyRentPrice, boolean isAvailable, String imagePath,
            String approvalStatus, String ownerName) {
        this.id = id;
        this.name = name;
        this.description = description;

        this.category = category;
        this.equipmentCondition = equipmentCondition;
        this.brand = brand;
        this.yearOfManufacture = yearOfManufacture;
        this.location = location;
        this.dailyRentPrice = dailyRentPrice;
        this.isAvailable = isAvailable;
        this.imagePath = imagePath;
        this.approvalStatus = approvalStatus;
        this.ownerName = ownerName;

    }

    // Getters & Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getEquipmentCondition() {
        return equipmentCondition;
    }

    public void setEquipmentCondition(String equipmentCondition) {
        this.equipmentCondition = equipmentCondition;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public Integer getYearOfManufacture() {
        return yearOfManufacture;
    }

    public void setYearOfManufacture(Integer yearOfManufacture) {
        this.yearOfManufacture = yearOfManufacture;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public BigDecimal getDailyRentPrice() {
        return dailyRentPrice;
    }

    public void setDailyRentPrice(BigDecimal dailyRentPrice) {
        this.dailyRentPrice = dailyRentPrice;
    }

    public boolean isAvailable() {
        return isAvailable;
    }

    public void setAvailable(boolean available) {
        isAvailable = available;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getApprovalStatus() {
        return approvalStatus;
    }

    public void setApprovalStatus(String approvalStatus) {
        this.approvalStatus = approvalStatus;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getCapacity() {
        return capacity;
    }

    public void setCapacity(String capacity) {
        this.capacity = capacity;
    }

    public String getCropsSuitable() {
        return cropsSuitable;
    }

    public void setCropsSuitable(String cropsSuitable) {
        this.cropsSuitable = cropsSuitable;
    }

    public String getSeason() {
        return season;
    }

    public void setSeason(String season) {
        this.season = season;
    }
}
