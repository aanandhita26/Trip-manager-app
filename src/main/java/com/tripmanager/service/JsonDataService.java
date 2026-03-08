package com.tripmanager.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tripmanager.model.Trip;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class JsonDataService {
    private static final String TRIPS_JSON_FILE = "trips.json";
    private final ObjectMapper objectMapper = new ObjectMapper();
    private List<Trip> trips = new ArrayList<>();
    private long nextId = 1;

    @PostConstruct
    public void init() {
        // Configure ObjectMapper for Java 8 date/time
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        objectMapper.enable(SerializationFeature.INDENT_OUTPUT);

        loadTripsFromFile();
        calculateNextId();
    }

    private void loadTripsFromFile() {
        try {
            File file = new File(TRIPS_JSON_FILE);
            if (file.exists() && file.length() > 0) {
                trips = objectMapper.readValue(file,
                        objectMapper.getTypeFactory().constructCollectionType(List.class, Trip.class));
                System.out.println("Loaded " + trips.size() + " trips from " + TRIPS_JSON_FILE);
            } else {
                trips = new ArrayList<>();
                System.out.println("No existing data file found. Starting with empty trip list.");
            }
        } catch (IOException e) {
            System.err.println("Error loading trips from file: " + e.getMessage());
            trips = new ArrayList<>();
        }
    }

    private void calculateNextId() {
        nextId = trips.stream()
                .mapToLong(trip -> trip.getId() != null ? trip.getId() : 0)
                .max()
                .orElse(0) + 1;
    }

    public void saveTripsToFile() {
        try {
            objectMapper.writeValue(new File(TRIPS_JSON_FILE), trips);
            System.out.println("Saved " + trips.size() + " trips to " + TRIPS_JSON_FILE);
        } catch (IOException e) {
            System.err.println("Error saving trips to file: " + e.getMessage());
        }
    }

    public List<Trip> getTrips() {
        return new ArrayList<>(trips);
    }

    public void setTrips(List<Trip> trips) {
        this.trips = new ArrayList<>(trips);
        saveTripsToFile();
    }

    public long getNextId() {
        return nextId++;
    }

    public void updateNextId() {
        calculateNextId();
    }
}