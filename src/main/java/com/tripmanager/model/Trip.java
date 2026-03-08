package com.tripmanager.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Trip {
    private Long id;
    private String name;
    private String destinationCity;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    private double totalBudget;
    private List<BudgetCategory> budgetCategories = new ArrayList<>();
    private List<Expense> expenses = new ArrayList<>();
    private List<Image> images = new ArrayList<>();

    public Trip() {}

    public Trip(Long id, String name, String destinationCity, LocalDate startDate, LocalDate endDate, double totalBudget) {
        this.id = id;
        this.name = name;
        this.destinationCity = destinationCity;
        this.startDate = startDate;
        this.endDate = endDate;
        this.totalBudget = totalBudget;
    }

    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDestinationCity() { return destinationCity; }
    public void setDestinationCity(String destinationCity) { this.destinationCity = destinationCity; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public double getTotalBudget() { return totalBudget; }
    public void setTotalBudget(double totalBudget) { this.totalBudget = totalBudget; }
    public List<BudgetCategory> getBudgetCategories() { return budgetCategories; }
    public void setBudgetCategories(List<BudgetCategory> budgetCategories) { this.budgetCategories = budgetCategories; }
    public List<Expense> getExpenses() { return expenses; }
    public void setExpenses(List<Expense> expenses) { this.expenses = expenses; }
    public List<Image> getImages() { return images; }
    public void setImages(List<Image> images) { this.images = images; }
}