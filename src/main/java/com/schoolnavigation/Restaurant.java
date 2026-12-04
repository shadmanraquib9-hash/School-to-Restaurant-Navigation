
package com.schoolnavigation;

public class Restaurant {

    private final String name;
    private final String address;
    private final String neighbourhood;
    private final String ward;
    private final double latitude;
    private final double longitude;

    public Restaurant(String name, String address,
                      String neighbourhood, String ward,
                      double latitude, double longitude) {

        this.name = name;
        this.address = address;
        this.neighbourhood = neighbourhood;
        this.ward = ward;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public String getNeighbourhood() {
        return neighbourhood;
    }

    public String getWard() {
        return ward;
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
