package com.jecrc;

public class College {

    private String collegeName;
    private String location;

    // Setter methods
    public void setCollegeName(String collegeName) {
        this.collegeName = collegeName;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    // Getter methods
    public String getCollegeName() {
        return collegeName;
    }

    public String getLocation() {
        return location;
    }

    public void displayCollege() {
        System.out.println("College Name: " + collegeName);
        System.out.println("Location: " + location);
    }
}