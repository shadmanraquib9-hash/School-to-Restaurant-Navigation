package com.schoolnavigation;

public class Crime {

    private final String category;
    private final String group;
    private final String type;
    private final String intersection;
    private final String reportedYear;

    // Coordinates from the CSV are in Web Mercator (EPSG:3857).
    private final double x;
    private final double y;

    public Crime(String category, String group, String type,
                 String intersection, String reportedYear,
                 double x, double y) {

        this.category = category;
        this.group = group;
        this.type = type;
        this.intersection = intersection;
        this.reportedYear = reportedYear;
        this.x = x;
        this.y = y;
    }

    public String getCategory() {
        return category;
    }

    public String getGroup() {
        return group;
    }

    public String getType() {
        return type;
    }

    public String getIntersection() {
        return intersection;
    }

    public String getReportedYear() {
        return reportedYear;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }
}