
package com.schoolnavigation;

public class School {

    private final String name;
    private final String type;
    private final String grades;
    private final String address;
    private final String postalCode;
    private final double latitude;
    private final double longitude;

    public School(String name, String type, String grades,
                  String address, String postalCode,
                  double latitude, double longitude) {

        this.name = name;
        this.type = type;
        this.grades = grades;
        this.address = address;
        this.postalCode = postalCode;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public String getGrades() {
        return grades;
    }

    public String getAddress() {
        return address;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    @Override
    public String toString() {
        return name;
    }
}