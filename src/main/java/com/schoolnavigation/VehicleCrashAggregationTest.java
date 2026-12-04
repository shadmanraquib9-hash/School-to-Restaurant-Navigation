package com.schoolnavigation;

import java.util.List;

public class VehicleCrashAggregationTest {

    public static void main(String[] args) throws Exception {

        List<VehicleCrash> crashes =
                VehicleCrashDataLoader.loadCrashes();

        List<VehicleCrash> aggregated =
                VehicleCrashAggregator.aggregateByIntersection(crashes);

        System.out.println("Original records: " + crashes.size());
        System.out.println("Unique intersections: " + aggregated.size());

        for (int i = 0; i < Math.min(10, aggregated.size()); i++) {

            VehicleCrash crash = aggregated.get(i);

            System.out.println(
                    crash.getLocationDescription() + " | " +
                            crash.getCollisionCount()
            );
        }
    }
}