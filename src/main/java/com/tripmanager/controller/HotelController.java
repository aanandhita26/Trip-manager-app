package com.tripmanager.controller;

import com.tripmanager.model.Hotel;
import com.tripmanager.service.HotelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/hotels")
@CrossOrigin(origins = "*")
public class HotelController {

    @Autowired
    private HotelService hotelService;

    @GetMapping("/city/{cityName}")
    public ResponseEntity<?> getHotelsByCity(@PathVariable String cityName) {
        try {
            List<Hotel> hotels = hotelService.getHotelsByCity(cityName);

            if (hotels.isEmpty()) {
                Map<String, String> response = new HashMap<>();
                if (hotelService.isCitySupported(cityName)) {
                    response.put("message", "No hotels found for " + cityName);
                    response.put("type", "info");
                } else {
                    response.put("message", "No recommendations available for " + cityName + " at this moment");
                    response.put("type", "warning");
                }
                return ResponseEntity.ok(response);
            }

            return ResponseEntity.ok(hotels);

        } catch (Exception e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("message", "Error fetching hotel recommendations: " + e.getMessage());
            errorResponse.put("type", "error");
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @GetMapping("/supported-cities")
    public ResponseEntity<String[]> getSupportedCities() {
        return ResponseEntity.ok(hotelService.getSupportedCities());
    }

    @GetMapping("/check-support/{cityName}")
    public ResponseEntity<Boolean> isCitySupported(@PathVariable String cityName) {
        return ResponseEntity.ok(hotelService.isCitySupported(cityName));
    }
}