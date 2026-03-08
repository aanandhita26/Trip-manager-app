package com.tripmanager.service;

import com.tripmanager.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.web.multipart.MultipartFile;

@Service
public class TripService {

    @Autowired
    private JsonDataService jsonDataService;
    @Autowired
    private FileStorageService fileStorageService;
    public BudgetCategory addBudgetCategory(Long tripId, BudgetCategory category) {
        List<Trip> trips = jsonDataService.getTrips();
        Optional<Trip> optionalTrip = trips.stream()
                .filter(trip -> trip.getId().equals(tripId))
                .findFirst();

        if (optionalTrip.isPresent()) {
            Trip trip = optionalTrip.get();

            // Check if adding this category would exceed total budget
            double currentTotalAllocated = trip.getBudgetCategories().stream()
                    .mapToDouble(BudgetCategory::getAllocatedAmount)
                    .sum();
            double newTotal = currentTotalAllocated + category.getAllocatedAmount();

            if (newTotal > trip.getTotalBudget()) {
                throw new IllegalArgumentException("Adding this category would exceed the total budget. Current allocated: "
                        + currentTotalAllocated + ", New category: " + category.getAllocatedAmount()
                        + ", Total budget: " + trip.getTotalBudget());
            }

            category.setId(generateNextCategoryId(trip));
            trip.getBudgetCategories().add(category);
            jsonDataService.setTrips(trips);
            return category;
        }
        return null;
    }

    public BudgetCategory updateBudgetCategory(Long tripId, Long categoryId, BudgetCategory updatedCategory) {
        List<Trip> trips = jsonDataService.getTrips();
        Optional<Trip> optionalTrip = trips.stream()
                .filter(trip -> trip.getId().equals(tripId))
                .findFirst();

        if (optionalTrip.isPresent()) {
            Trip trip = optionalTrip.get();
            Optional<BudgetCategory> existingCategory = trip.getBudgetCategories().stream()
                    .filter(cat -> cat.getId().equals(categoryId))
                    .findFirst();

            if (existingCategory.isPresent()) {
                BudgetCategory category = existingCategory.get();

                // Check if updating this category would exceed total budget
                double currentTotalAllocated = trip.getBudgetCategories().stream()
                        .mapToDouble(cat -> cat.getId().equals(categoryId) ? 0 : cat.getAllocatedAmount())
                        .sum();
                double newTotal = currentTotalAllocated + updatedCategory.getAllocatedAmount();

                if (newTotal > trip.getTotalBudget()) {
                    throw new IllegalArgumentException("Updating this category would exceed the total budget. Current allocated: "
                            + currentTotalAllocated + ", Updated category: " + updatedCategory.getAllocatedAmount()
                            + ", Total budget: " + trip.getTotalBudget());
                }

                // Ensure spent amount doesn't exceed new allocated amount
                if (updatedCategory.getAllocatedAmount() < category.getSpentAmount()) {
                    throw new IllegalArgumentException("New allocated amount cannot be less than already spent amount. Spent: "
                            + category.getSpentAmount() + ", New allocated: " + updatedCategory.getAllocatedAmount());
                }

                category.setCategoryName(updatedCategory.getCategoryName());
                category.setAllocatedAmount(updatedCategory.getAllocatedAmount());

                jsonDataService.setTrips(trips);
                return category;
            }
        }
        return null;
    }

    public void deleteBudgetCategory(Long tripId, Long categoryId) {
        List<Trip> trips = jsonDataService.getTrips();
        Optional<Trip> optionalTrip = trips.stream()
                .filter(trip -> trip.getId().equals(tripId))
                .findFirst();

        if (optionalTrip.isPresent()) {
            Trip trip = optionalTrip.get();
            trip.getBudgetCategories().removeIf(cat -> cat.getId().equals(categoryId));
            jsonDataService.setTrips(trips);
        }
    }

    public Trip updateTotalBudget(Long tripId, double newTotalBudget) {
        List<Trip> trips = jsonDataService.getTrips();
        Optional<Trip> optionalTrip = trips.stream()
                .filter(trip -> trip.getId().equals(tripId))
                .findFirst();

        if (optionalTrip.isPresent()) {
            Trip trip = optionalTrip.get();

            // Check if new budget is less than already allocated amount
            double currentAllocated = trip.getBudgetCategories().stream()
                    .mapToDouble(BudgetCategory::getAllocatedAmount)
                    .sum();

            if (newTotalBudget < currentAllocated) {
                throw new IllegalArgumentException("New total budget cannot be less than already allocated amount. Allocated: "
                        + currentAllocated + ", New budget: " + newTotalBudget);
            }

            // Check if new budget is less than already spent amount
            double currentSpent = trip.getBudgetCategories().stream()
                    .mapToDouble(BudgetCategory::getSpentAmount)
                    .sum();

            if (newTotalBudget < currentSpent) {
                throw new IllegalArgumentException("New total budget cannot be less than already spent amount. Spent: "
                        + currentSpent + ", New budget: " + newTotalBudget);
            }

            trip.setTotalBudget(newTotalBudget);
            jsonDataService.setTrips(trips);
            return trip;
        }
        return null;
    }

    public double getRemainingBudget(Long tripId) {
        Optional<Trip> trip = getTripById(tripId);
        if (trip.isPresent()) {
            double allocated = trip.get().getBudgetCategories().stream()
                    .mapToDouble(BudgetCategory::getAllocatedAmount)
                    .sum();
            return trip.get().getTotalBudget() - allocated;
        }
        return 0;
    }

    public List<Trip> getAllTrips() {
        return jsonDataService.getTrips();
    }

    public Optional<Trip> getTripById(Long id) {
        return jsonDataService.getTrips().stream()
                .filter(trip -> trip.getId() != null && trip.getId().equals(id))
                .findFirst();
    }

    public Trip createTrip(Trip trip) {
        List<Trip> trips = jsonDataService.getTrips();
        trip.setId(jsonDataService.getNextId());

        // Initialize empty lists to avoid null pointers
        if (trip.getBudgetCategories() == null) {
            trip.setBudgetCategories(new ArrayList<>());
        }
        if (trip.getExpenses() == null) {
            trip.setExpenses(new ArrayList<>());
        }
        if (trip.getImages() == null) {
            trip.setImages(new ArrayList<>());
        }

        trips.add(trip);
        jsonDataService.setTrips(trips);
        return trip;
    }

    public Trip updateTrip(Long id, Trip tripDetails) {
        List<Trip> trips = jsonDataService.getTrips();
        Optional<Trip> optionalTrip = trips.stream()
                .filter(trip -> trip.getId().equals(id))
                .findFirst();

        if (optionalTrip.isPresent()) {
            Trip trip = optionalTrip.get();
            trip.setName(tripDetails.getName());
            trip.setDestinationCity(tripDetails.getDestinationCity());
            trip.setStartDate(tripDetails.getStartDate());
            trip.setEndDate(tripDetails.getEndDate());
            trip.setTotalBudget(tripDetails.getTotalBudget());

            jsonDataService.setTrips(trips);
            return trip;
        }
        return null;
    }

    // Add this method to TripService.java
    public boolean deleteTrip(Long id) {
        List<Trip> trips = jsonDataService.getTrips();
        Optional<Trip> tripToDelete = trips.stream()
                .filter(trip -> trip.getId().equals(id))
                .findFirst();

        if (tripToDelete.isPresent()) {
            // Delete the trip's image folder
            deleteTripImages(id);

            // Remove trip from list
            trips.removeIf(trip -> trip.getId().equals(id));
            jsonDataService.setTrips(trips);
            return true;
        }
        return false;
    }

    private void deleteTripImages(Long tripId) {
        try {
            Path tripImageDir = Paths.get("uploads", tripId.toString());
            if (Files.exists(tripImageDir)) {
                // Delete all files in the directory
                Files.walk(tripImageDir)
                        .sorted(Comparator.reverseOrder())
                        .map(Path::toFile)
                        .forEach(File::delete);
                System.out.println("Deleted image directory for trip: " + tripId);
            }
        } catch (IOException e) {
            System.err.println("Error deleting trip images for trip " + tripId + ": " + e.getMessage());
        }
    }


    public Expense addExpense(Long tripId, Expense expense) {
        List<Trip> trips = jsonDataService.getTrips();
        Optional<Trip> optionalTrip = trips.stream()
                .filter(trip -> trip.getId().equals(tripId))
                .findFirst();

        if (optionalTrip.isPresent()) {
            Trip trip = optionalTrip.get();
            expense.setId(generateNextExpenseId(trip));
            trip.getExpenses().add(expense);

            // Update spent amount in budget category
            trip.getBudgetCategories().stream()
                    .filter(cat -> cat.getCategoryName().equals(expense.getCategory()))
                    .findFirst()
                    .ifPresent(cat -> cat.setSpentAmount(cat.getSpentAmount() + expense.getAmount()));

            jsonDataService.setTrips(trips);
            return expense;
        }
        return null;
    }

    // Add these methods to TripService class

    public Image addImage(Long tripId, MultipartFile file, String description) {
        List<Trip> trips = jsonDataService.getTrips();
        Optional<Trip> optionalTrip = trips.stream()
                .filter(trip -> trip.getId().equals(tripId))
                .findFirst();

        if (optionalTrip.isPresent()) {
            Trip trip = optionalTrip.get();

            try {
                // Store the file
                String fileName = fileStorageService.storeFile(file, tripId);

                // Create image object
                Image image = new Image();
                image.setId(generateNextImageId(trip));
                image.setFileName(fileName); // Use actual saved filename
                image.setFilePath("/uploads/" + tripId + "/" + fileName);
                image.setDescription(description);
                image.setUploadDate(fileStorageService.getCurrentDateTime());
                image.setFileSize(file.getSize());

                trip.getImages().add(image);
                jsonDataService.setTrips(trips);
                return image;

            } catch (Exception e) {
                throw new RuntimeException("Failed to upload image: " + e.getMessage());
            }
        }
        return null;
    }

    public byte[] getImageFile(Long tripId, String fileName) {
        try {

            Path filePath = fileStorageService.loadFile(fileName, tripId);
            return Files.readAllBytes(filePath);
        } catch (IOException e) {
            throw new RuntimeException("Could not read file: " + fileName, e);
        }
    }

    public Expense updateExpense(Long tripId, Long expenseId, Expense updatedExpense) {
        List<Trip> trips = jsonDataService.getTrips();
        Optional<Trip> optionalTrip = trips.stream()
                .filter(trip -> trip.getId().equals(tripId))
                .findFirst();
        if (optionalTrip.isPresent()) {
            Trip trip = optionalTrip.get();
            Optional<Expense> existingExpense = trip.getExpenses().stream()
                    .filter(exp -> exp.getId().equals(expenseId))
                    .findFirst();
            if (existingExpense.isPresent()) {
                Expense expense = existingExpense.get();
                // Remove spent amount from old category
                trip.getBudgetCategories().stream()
                        .filter(cat -> cat.getCategoryName().equals(expense.getCategory()))
                        .findFirst()
                        .ifPresent(cat -> cat.setSpentAmount(cat.getSpentAmount() - expense.getAmount()));
                // Update expense fields
                expense.setDescription(updatedExpense.getDescription());
                expense.setAmount(updatedExpense.getAmount());
                expense.setDate(updatedExpense.getDate());
                expense.setCategory(updatedExpense.getCategory());
                // Add spent amount to new category
                trip.getBudgetCategories().stream()
                        .filter(cat -> cat.getCategoryName().equals(expense.getCategory()))
                        .findFirst()
                        .ifPresent(cat -> cat.setSpentAmount(cat.getSpentAmount() + expense.getAmount()));
                jsonDataService.setTrips(trips);
                return expense;
            }
        }
        return null;
    }

    public boolean deleteExpense(Long tripId, Long expenseId) {
        List<Trip> trips = jsonDataService.getTrips();
        Optional<Trip> optionalTrip = trips.stream()
                .filter(trip -> trip.getId().equals(tripId))
                .findFirst();
        if (optionalTrip.isPresent()) {
            Trip trip = optionalTrip.get();
            Optional<Expense> existingExpense = trip.getExpenses().stream()
                    .filter(exp -> exp.getId().equals(expenseId))
                    .findFirst();
            if (existingExpense.isPresent()) {
                Expense expense = existingExpense.get();
                // Remove spent amount from category
                trip.getBudgetCategories().stream()
                        .filter(cat -> cat.getCategoryName().equals(expense.getCategory()))
                        .findFirst()
                        .ifPresent(cat -> cat.setSpentAmount(cat.getSpentAmount() - expense.getAmount()));
                trip.getExpenses().removeIf(exp -> exp.getId().equals(expenseId));
                jsonDataService.setTrips(trips);
                return true;
            }
        }
        return false;
    }

    public List<Image> getImagesForTrip(Long tripId) {
        Optional<Trip> trip = getTripById(tripId);
        if (trip.isPresent()) {
            return trip.get().getImages();
        }
        return new ArrayList<>();
    }

    private Long generateNextCategoryId(Trip trip) {
        return trip.getBudgetCategories().stream()
                .mapToLong(BudgetCategory::getId)
                .max()
                .orElse(0L) + 1L;
    }

    private Long generateNextExpenseId(Trip trip) {
        return trip.getExpenses().stream()
                .mapToLong(Expense::getId)
                .max()
                .orElse(0L) + 1L;
    }

    private Long generateNextImageId(Trip trip) {
        return trip.getImages().stream()
                .mapToLong(Image::getId)
                .max()
                .orElse(0L) + 1L;
    }
}
