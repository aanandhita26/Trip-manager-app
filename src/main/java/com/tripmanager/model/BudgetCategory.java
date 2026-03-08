package com.tripmanager.model;

public class BudgetCategory {
    private Long id;
    private String categoryName;
    private double allocatedAmount;
    private double spentAmount;

    public BudgetCategory() {}

    public BudgetCategory(Long id, String categoryName, double allocatedAmount) {
        this.id = id;
        this.categoryName = categoryName;
        this.allocatedAmount = allocatedAmount;
        this.spentAmount = 0.0;
    }

    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public double getAllocatedAmount() { return allocatedAmount; }
    public void setAllocatedAmount(double allocatedAmount) { this.allocatedAmount = allocatedAmount; }
    public double getSpentAmount() { return spentAmount; }
    public void setSpentAmount(double spentAmount) { this.spentAmount = spentAmount; }
}