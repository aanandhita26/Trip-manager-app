package com.tripmanager.controller;

import com.tripmanager.model.Attraction;
import com.tripmanager.service.AttractionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/attractions")
@CrossOrigin(origins = "*")
public class AttractionController {

    @Autowired
    private AttractionService attractionService;

    @GetMapping("/city/{cityName}")
    public ResponseEntity<?> getAttractionsByCity(@PathVariable String cityName) {
        try {
            List<Attraction> attractions = attractionService.getAttractionsByCity(cityName);

            if (attractions.isEmpty()) {
                Map<String, String> response = new HashMap<>();
                if (attractionService.isCitySupported(cityName)) {
                    response.put("message", "No attractions found for " + cityName);
                    response.put("type", "info");
                } else {
                    response.put("message", "No recommendations available for " + cityName + " at this moment");
                    response.put("type", "warning");
                }
                return ResponseEntity.ok(response);
            }

            return ResponseEntity.ok(attractions);

        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("message", "Error fetching attraction recommendations: " + e.getMessage());
            errorResponse.put("type", "error");
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @GetMapping("/supported-cities")
    public ResponseEntity<String[]> getSupportedCities() {
        return ResponseEntity.ok(attractionService.getSupportedCities());
    }

    @GetMapping("/check-support/{cityName}")
    public ResponseEntity<Boolean> isCitySupported(@PathVariable String cityName) {
        return ResponseEntity.ok(attractionService.isCitySupported(cityName));
    }
}