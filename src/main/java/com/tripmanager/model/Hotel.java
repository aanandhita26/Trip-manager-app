package com.tripmanager.model;

import java.util.List;

public class Hotel {
    private Long id;
    private String name;
    private double rating;
    private String address;
    private String foodType;
    private double pricePerNight;
    private List<String> amenities;
    private String bookingLink; // Add this field

    public Hotel() {}

    public Hotel(Long id, String name, double rating, String address, String foodType,
                 double pricePerNight, List<String> amenities, String bookingLink) {
        this.id = id;
        this.name = name;
        this.rating = rating;
        this.address = address;
        this.foodType = foodType;
        this.pricePerNight = pricePerNight;
        this.amenities = amenities;
        this.bookingLink = bookingLink;
    }

    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getFoodType() { return foodType; }
    public void setFoodType(String foodType) { this.foodType = foodType; }
    public double getPricePerNight() { return pricePerNight; }
    public void setPricePerNight(double pricePerNight) { this.pricePerNight = pricePerNight; }
    public List<String> getAmenities() { return amenities; }
    public void setAmenities(List<String> amenities) { this.amenities = amenities; }
    public String getBookingLink() { return bookingLink; }
    public void setBookingLink(String bookingLink) { this.bookingLink = bookingLink; }
}