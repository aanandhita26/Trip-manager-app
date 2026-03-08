package com.tripmanager.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tripmanager.model.Hotel;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Service
public class HotelService {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final String[] SUPPORTED_CITIES = {"hyderabad", "chennai", "paris", "goa"};

    @PostConstruct
    public void init() {
        System.out.println("HotelService initialized with supported cities: hyderabad, chennai, paris, goa");
    }

    public List<Hotel> getHotelsByCity(String cityName) {
        if (cityName == null) {
            return new ArrayList<>();
        }

        String normalizedCity = cityName.toLowerCase().trim();

        // Check if city is supported
        boolean isSupported = false;
        for (String supportedCity : SUPPORTED_CITIES) {
            if (supportedCity.equals(normalizedCity)) {
                isSupported = true;
                break;
            }
        }

        if (!isSupported) {
            return new ArrayList<>(); // Return empty list for unsupported cities
        }

        try {
            String resourcePath = "/hotels/" + normalizedCity + ".json";
            InputStream inputStream = getClass().getResourceAsStream(resourcePath);

            if (inputStream == null) {
                System.err.println("Hotel data file not found: " + resourcePath);
                return new ArrayList<>();
            }

            List<Hotel> hotels = objectMapper.readValue(inputStream,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, Hotel.class));

            System.out.println("Loaded " + hotels.size() + " hotels for city: " + cityName);
            return hotels;

        } catch (Exception e) {
            System.err.println("Error loading hotels for city " + cityName + ": " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public boolean isCitySupported(String cityName) {
        if (cityName == null) return false;

        String normalizedCity = cityName.toLowerCase().trim();
        for (String supportedCity : SUPPORTED_CITIES) {
            if (supportedCity.equals(normalizedCity)) {
                return true;
            }
        }
        return false;
    }

    public String[] getSupportedCities() {
        return SUPPORTED_CITIES.clone();
    }
}