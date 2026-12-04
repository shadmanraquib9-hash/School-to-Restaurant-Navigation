
package com.schoolnavigation;

public class VehicleCrash {

    private final String year;
    private final String locationType;
    private final String locationDescription;
    private final int collisionCount;

    private double x;
    private double y;

    public VehicleCrash(String year, String locationType,
                        String locationDescription,
                        int collisionCount) {

        this.year = year;
        this.locationType = locationType;
        this.locationDescription = locationDescription;
        this.collisionCount = collisionCount;
    }

    public String getYear() {
        return year;
    }

    public String getLocationType() {
        return locationType;
    }

    public String getLocationDescription() {
        return locationDescription;
    }

    public int getCollisionCount() {
        return collisionCount;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public void setCoordinates(double x, double y) {
        this.x = x;
        this.y = y;
    }
}
