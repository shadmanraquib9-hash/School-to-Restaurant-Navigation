
package com.schoolnavigation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class VehicleCrashAggregator {

    public static List<VehicleCrash> aggregateByIntersection(
            List<VehicleCrash> crashes) {

        Map<String, Integer> collisionTotals = new LinkedHashMap<>();
        Map<String, VehicleCrash> originalRecords = new LinkedHashMap<>();

        for (VehicleCrash crash : crashes) {

            String intersection = crash.getLocationDescription()
                    .trim()
                    .toUpperCase();

            collisionTotals.merge(
                    intersection,
                    crash.getCollisionCount(),
                    Integer::sum
            );

            originalRecords.putIfAbsent(intersection, crash);
        }

        List<VehicleCrash> aggregatedCrashes = new ArrayList<>();

        for (Map.Entry<String, Integer> entry :
                collisionTotals.entrySet()) {

            VehicleCrash original =
                    originalRecords.get(entry.getKey());

            VehicleCrash aggregated = new VehicleCrash(
                    "All Years",
                    original.getLocationType(),
                    original.getLocationDescription(),
                    entry.getValue()
            );

            aggregatedCrashes.add(aggregated);
        }

        return aggregatedCrashes;
    }
}
