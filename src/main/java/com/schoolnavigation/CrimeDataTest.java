package com.schoolnavigation;

import java.io.IOException;
import java.util.List;

public class CrimeDataTest {

    public static void main(String[] args) {

        try {
            List<Crime> crimes = CrimeDataLoader.loadCrimes();

            System.out.println("Total crime records: " + crimes.size());

            if (!crimes.isEmpty()) {
                Crime first = crimes.get(0);

                System.out.println("Category: " + first.getCategory());
                System.out.println("Group: " + first.getGroup());
                System.out.println("Type: " + first.getType());
                System.out.println("Intersection: " + first.getIntersection());
                System.out.println("Year: " + first.getReportedYear());
                System.out.println("X: " + first.getX());
                System.out.println("Y: " + first.getY());
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}