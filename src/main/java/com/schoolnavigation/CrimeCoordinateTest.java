package com.schoolnavigation;

import com.esri.arcgisruntime.geometry.GeometryEngine;
import com.esri.arcgisruntime.geometry.Point;
import com.esri.arcgisruntime.geometry.SpatialReferences;

import java.util.List;

public class CrimeCoordinateTest {

    public static void main(String[] args) throws Exception {

        List<Crime> crimes = CrimeDataLoader.loadCrimes();

        if (crimes.isEmpty()) {
            System.out.println("No crime records found.");
            return;
        }

        Crime crime = crimes.get(0);

        Point webMercatorPoint = new Point(
                crime.getX(),
                crime.getY(),
                SpatialReferences.getWebMercator()
        );

        Point geographicPoint = (Point) GeometryEngine.project(
                webMercatorPoint,
                SpatialReferences.getWgs84()
        );

        System.out.println("Original coordinates:");
        System.out.println("X: " + crime.getX());
        System.out.println("Y: " + crime.getY());

        System.out.println("\nConverted coordinates:");
        System.out.println("Longitude: " + geographicPoint.getX());
        System.out.println("Latitude: " + geographicPoint.getY());
    }
}