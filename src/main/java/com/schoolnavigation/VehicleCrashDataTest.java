package com.schoolnavigation;

import java.util.List;

public class VehicleCrashDataTest {

    public static void main(String[] args) throws Exception {

        List<VehicleCrash> crashes =
                VehicleCrashDataLoader.loadCrashes();

        System.out.println("Total records: " + crashes.size());

        for (int i = 0; i < Math.min(5, crashes.size()); i++) {

            VehicleCrash crash = crashes.get(i);

            System.out.println(
                    crash.getYear() + " | " +
                            crash.getLocationType() + " | " +
                            crash.getLocationDescription() + " | " +
                            crash.getCollisionCount()
            );
        }
    }
}