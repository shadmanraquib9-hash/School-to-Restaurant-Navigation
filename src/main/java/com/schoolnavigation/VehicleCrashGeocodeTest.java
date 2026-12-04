
package com.schoolnavigation;

import com.esri.arcgisruntime.ArcGISRuntimeEnvironment;
import com.esri.arcgisruntime.concurrent.ListenableFuture;
import com.esri.arcgisruntime.geometry.Point;
import com.esri.arcgisruntime.geometry.SpatialReferences;
import com.esri.arcgisruntime.tasks.geocode.GeocodeParameters;
import com.esri.arcgisruntime.tasks.geocode.GeocodeResult;
import com.esri.arcgisruntime.tasks.geocode.LocatorTask;

import java.util.List;

public class VehicleCrashGeocodeTest {

    public static void main(String[] args) throws Exception {

        // Use the existing API key from Windows environment variables.
        String apiKey = System.getenv("ARCGIS_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "ARCGIS_API_KEY environment variable not found."
            );
        }

        ArcGISRuntimeEnvironment.setApiKey(apiKey);

        // Load and aggregate collision records.
        List<VehicleCrash> crashes =
                VehicleCrashDataLoader.loadCrashes();

        List<VehicleCrash> aggregated =
                VehicleCrashAggregator.aggregateByIntersection(crashes);

        if (aggregated.isEmpty()) {
            System.out.println("No intersections found.");
            return;
        }

        // Select the first intersection for testing.
        VehicleCrash crash = aggregated.get(0);

        String address = crash.getLocationDescription()
                + ", Edmonton, Alberta, Canada";

        // Create the ArcGIS geocoding service.
        LocatorTask locatorTask = new LocatorTask(
                "https://geocode-api.arcgis.com/arcgis/rest/services/World/GeocodeServer"
        );

        // Configure the search.
        GeocodeParameters parameters = new GeocodeParameters();

        parameters.setCountryCode("CAN");
        parameters.setMaxResults(1);

        parameters.setPreferredSearchLocation(
                new Point(
                        -113.5,
                        53.5,
                        SpatialReferences.getWgs84()
                )
        );

        // Request coordinates in Web Mercator.
        parameters.setOutputSpatialReference(
                SpatialReferences.getWebMercator()
        );

        // Geocode the intersection.
        ListenableFuture<List<GeocodeResult>> future =
                locatorTask.geocodeAsync(address, parameters);

        List<GeocodeResult> results = future.get();

        if (results.isEmpty()) {
            System.out.println("No matching intersection found.");
            return;
        }

        GeocodeResult result = results.get(0);

        Point location = result.getDisplayLocation();

        // Save the coordinates.
        crash.setCoordinates(
                location.getX(),
                location.getY()
        );

        System.out.println("Original intersection:");
        System.out.println(crash.getLocationDescription());

        System.out.println("\nGeocoding result:");
        System.out.println(result.getLabel());

        System.out.println("\nMatch score:");
        System.out.println(result.getScore());

        System.out.println("\nCoordinates:");
        System.out.println("X: " + crash.getX());
        System.out.println("Y: " + crash.getY());
    }
}
