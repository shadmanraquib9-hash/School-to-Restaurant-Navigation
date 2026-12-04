package com.schoolnavigation;

import java.util.List;

public class SchoolDataTest {

    public static void main(String[] args) {

        try {
            List<School> schools = SchoolDataLoader.loadSchools();

            System.out.println("Schools loaded: " + schools.size());

            for (int i = 0; i < Math.min(5, schools.size()); i++) {
                School school = schools.get(i);

                System.out.println(
                        school.getName() + " | "
                                + school.getLatitude() + " | "
                                + school.getLongitude()
                );
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
