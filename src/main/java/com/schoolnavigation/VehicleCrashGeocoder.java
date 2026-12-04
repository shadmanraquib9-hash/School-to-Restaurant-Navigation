
package com.schoolnavigation;

import com.esri.arcgisruntime.concurrent.ListenableFuture;
import com.esri.arcgisruntime.geometry.Point;
import com.esri.arcgisruntime.geometry.SpatialReferences;
import com.esri.arcgisruntime.tasks.geocode.GeocodeParameters;
import com.esri.arcgisruntime.tasks.geocode.GeocodeResult;
import com.esri.arcgisruntime.tasks.geocode.LocatorTask;

import java.util.List;

public class VehicleCrashGeocoder {

    private static final double MINIMUM_SCORE = 80.0;

    public static void geocodeAll(List<VehicleCrash> crashes)
            throws Exception {

        LocatorTask locatorTask = new LocatorTask(
                "https://geocode-api.arcgis.com/arcgis/rest/services/World/GeocodeServer"
        );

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

        parameters.setOutputSpatialReference(
                SpatialReferences.getWebMercator()
        );

        int successful = 0;
        int skipped = 0;

        for (VehicleCrash crash : crashes) {

            String address = crash.getLocationDescription()
                    + ", Edmonton, Alberta, Canada";

            try {

                ListenableFuture<List<GeocodeResult>> future =
                        locatorTask.geocodeAsync(address, parameters);

                List<GeocodeResult> results = future.get();

                if (results.isEmpty()) {
                    System.out.println(
                            "No match: " + crash.getLocationDescription()
                    );

                    skipped++;
                    continue;
                }

                GeocodeResult result = results.get(0);

                if (result.getScore() < MINIMUM_SCORE) {

                    System.out.println(
                            "Low match score: " + result.getScore()
                    );

                    System.out.println(
                            "Original: " + crash.getLocationDescription()
                    );

                    System.out.println(
                            "Suggested: " + result.getLabel()
                    );

                    System.out.println("-------------------------");

                    skipped++;
                    continue;
                }

                Point location = result.getDisplayLocation();

                crash.setCoordinates(
                        location.getX(),
                        location.getY()
                );

                successful++;

                System.out.println(
                        successful + ". Original: " +
                                crash.getLocationDescription()
                );

                System.out.println(
                        "   Matched: " + result.getLabel()
                );

                System.out.println(
                        "   Score: " + result.getScore()
                );

            } catch (Exception e) {

                System.out.println(
                        "Failed: " + crash.getLocationDescription()
                );

                skipped++;
            }
        }

        System.out.println("\nGeocoding completed.");
        System.out.println("Successful: " + successful);
        System.out.println("Skipped: " + skipped);
    }
}
