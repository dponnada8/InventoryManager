package com.inventorymanager.model;

import java.time.LocalDateTime;

public class Item {

    private int id;
    private String sku;
    private String name;
    private int categoryId;
    private String supplierName;
    private int quantity;
    private double unitPrice;
    private int reorderThreshold;
    private boolean deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private String categoryName;

    public Item() {}

    public Item(String sku, String name, int categoryId, String supplierName,
                int quantity, double unitPrice, int reorderThreshold) {
        this.sku = sku;
        this.name = name;
        this.categoryId = categoryId;
        this.supplierName = supplierName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.reorderThreshold = reorderThreshold;
        this.deleted = false;
    }

    public boolean isLowStock() {
        return quantity <= reorderThreshold;
    }

    public double getTotalValue() {
        return quantity * unitPrice;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }

    public int getReorderThreshold() { return reorderThreshold; }
    public void setReorderThreshold(int reorderThreshold) { this.reorderThreshold = reorderThreshold; }

    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    @Override
    public String toString() {
        return "Item{id=" + id + ", sku='" + sku + "', name='" + name + "', qty=" + quantity + "}";
    }
}
