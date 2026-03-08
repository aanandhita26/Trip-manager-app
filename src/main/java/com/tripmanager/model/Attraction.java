package com.tripmanager.model;

public class Attraction {
    private Long id;
    private String name;
    private String address;
    private String distanceFromCenter;
    private double rating;
    private double ticketPrice;
    private String description;
    private String category;
    private String bestTimeToVisit;
    private String visitDuration;

    public Attraction() {}

    public Attraction(Long id, String name, String address, String distanceFromCenter,
                      double rating, double ticketPrice, String description,
                      String category, String bestTimeToVisit, String visitDuration) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.distanceFromCenter = distanceFromCenter;
        this.rating = rating;
        this.ticketPrice = ticketPrice;
        this.description = description;
        this.category = category;
        this.bestTimeToVisit = bestTimeToVisit;
        this.visitDuration = visitDuration;
    }

    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getDistanceFromCenter() { return distanceFromCenter; }
    public void setDistanceFromCenter(String distanceFromCenter) { this.distanceFromCenter = distanceFromCenter; }
    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }
    public double getTicketPrice() { return ticketPrice; }
    public void setTicketPrice(double ticketPrice) { this.ticketPrice = ticketPrice; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getBestTimeToVisit() { return bestTimeToVisit; }
    public void setBestTimeToVisit(String bestTimeToVisit) { this.bestTimeToVisit = bestTimeToVisit; }
    public String getVisitDuration() { return visitDuration; }
    public void setVisitDuration(String visitDuration) { this.visitDuration = visitDuration; }
}