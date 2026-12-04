
package com.schoolnavigation;

import com.esri.arcgisruntime.ArcGISRuntimeEnvironment;

import java.util.List;

public class VehicleCrashGeocodingTest {

    public static void main(String[] args) throws Exception {

        String apiKey = System.getenv("ARCGIS_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "ARCGIS_API_KEY not found."
            );
        }

        ArcGISRuntimeEnvironment.setApiKey(apiKey);

        List<VehicleCrash> crashes =
                VehicleCrashDataLoader.loadCrashes();

        List<VehicleCrash> aggregated =
                VehicleCrashAggregator.aggregateByIntersection(crashes);

        System.out.println(
                "Unique intersections: " + aggregated.size()
        );

        VehicleCrashGeocoder.geocodeAll(aggregated);
    }
}
