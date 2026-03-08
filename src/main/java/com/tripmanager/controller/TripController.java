package com.tripmanager.controller;

import com.tripmanager.model.*;
import com.tripmanager.service.TripService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/trips")
// Remove @CrossOrigin or use:
@CrossOrigin(origins = "*")
public class TripController {

    @Autowired
    private TripService tripService;

    @GetMapping
    public List<Trip> getAllTrips() {
        return tripService.getAllTrips();
    }
    @PutMapping("/{tripId}/budget-categories/{categoryId}")
    public ResponseEntity<?> updateBudgetCategory(
            @PathVariable Long tripId,
            @PathVariable Long categoryId,
            @RequestBody BudgetCategory updatedCategory) {
        try {
            BudgetCategory category = tripService.updateBudgetCategory(tripId, categoryId, updatedCategory);
            return category != null ? ResponseEntity.ok(category) : ResponseEntity.notFound().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @DeleteMapping("/{tripId}/budget-categories/{categoryId}")
    public ResponseEntity<Void> deleteBudgetCategory(
            @PathVariable Long tripId,
            @PathVariable Long categoryId) {
        tripService.deleteBudgetCategory(tripId, categoryId);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{tripId}/total-budget")
    public ResponseEntity<?> updateTotalBudget(
            @PathVariable Long tripId,
            @RequestBody double newTotalBudget) {
        try {
            Trip trip = tripService.updateTotalBudget(tripId, newTotalBudget);
            return trip != null ? ResponseEntity.ok(trip) : ResponseEntity.notFound().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/{tripId}/remaining-budget")
    public ResponseEntity<Double> getRemainingBudget(@PathVariable Long tripId) {
        double remaining = tripService.getRemainingBudget(tripId);
        return ResponseEntity.ok(remaining);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Trip> getTripById(@PathVariable Long id) {
        Optional<Trip> trip = tripService.getTripById(id);
        return trip.map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Trip createTrip(@RequestBody Trip trip) {
        return tripService.createTrip(trip);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Trip> updateTrip(@PathVariable Long id, @RequestBody Trip tripDetails) {
        Trip updatedTrip = tripService.updateTrip(id, tripDetails);
        return updatedTrip != null ? ResponseEntity.ok(updatedTrip) : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTrip(@PathVariable Long id) {
        try {
            boolean deleted = tripService.deleteTrip(id);
            if (deleted) {
                Map<String, String> response = new HashMap<>();
                response.put("message", "Trip deleted successfully");
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("message", "Error deleting trip: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @PostMapping("/{tripId}/budget-categories")
    public ResponseEntity<BudgetCategory> addBudgetCategory(@PathVariable Long tripId, @RequestBody BudgetCategory category) {
        BudgetCategory newCategory = tripService.addBudgetCategory(tripId, category);
        return newCategory != null ? ResponseEntity.ok(newCategory) : ResponseEntity.notFound().build();
    }

    @PostMapping("/{tripId}/expenses")
    public ResponseEntity<Expense> addExpense(@PathVariable Long tripId, @RequestBody Expense expense) {
        Expense newExpense = tripService.addExpense(tripId, expense);
        return newExpense != null ? ResponseEntity.ok(newExpense) : ResponseEntity.notFound().build();
    }

    @PutMapping("/{tripId}/expenses/{expenseId}")
    public ResponseEntity<Expense> updateExpense(@PathVariable Long tripId, @PathVariable Long expenseId, @RequestBody Expense updatedExpense) {
        Expense expense = tripService.updateExpense(tripId, expenseId, updatedExpense);
        return expense != null ? ResponseEntity.ok(expense) : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{tripId}/expenses/{expenseId}")
    public ResponseEntity<Void> deleteExpense(@PathVariable Long tripId, @PathVariable Long expenseId) {
        boolean deleted = tripService.deleteExpense(tripId, expenseId);
        return deleted ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }

    @PostMapping("/{tripId}/images/upload")
    public ResponseEntity<?> uploadImage(
            @PathVariable Long tripId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description) {

        try {
            // Validate file
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body("Please select a file to upload");
            }

            // Check file type
            String contentType = file.getContentType();
            if (contentType == null || (!contentType.equals("image/jpeg") && !contentType.equals("image/png") && !contentType.equals("image/jpg"))) {
                return ResponseEntity.badRequest().body("Only JPG, JPEG, and PNG images are allowed");
            }

            // Check file size (max 5MB)
            if (file.getSize() > 5 * 1024 * 1024) {
                return ResponseEntity.badRequest().body("File size must be less than 5MB");
            }

            Image image = tripService.addImage(tripId, file, description);
            return ResponseEntity.ok(image);

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Could not upload file: " + e.getMessage());
        }
    }

    @GetMapping("/{tripId}/images/{fileName:.+}")
    public ResponseEntity<byte[]> getImageFile(
            @PathVariable Long tripId,
            @PathVariable String fileName) {

        try {
            byte[] imageBytes = tripService.getImageFile(tripId, fileName);

            // Determine content type
            String contentType = "image/jpeg";
            if (fileName.toLowerCase().endsWith(".png")) {
                contentType = "image/png";
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .body(imageBytes);

        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/{tripId}/images")
    public ResponseEntity<List<Image>> getTripImages(@PathVariable Long tripId) {
        List<Image> images = tripService.getImagesForTrip(tripId);
        return ResponseEntity.ok(images);
    }
}