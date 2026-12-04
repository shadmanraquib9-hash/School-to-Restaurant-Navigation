package com.schoolnavigation;

import java.util.Objects;

// One ETS "school special" bus route (600-699) that serves a school.
// Scheduled times are intentionally not kept: the dataset only has times
// at one stop per route, not exact times for each stop.
public class SchoolSpecial {

    private final String schoolName;
    private final String board;
    private final String route;
    private final String headsign;
    private final String stop;
    private final int metres;   // Walking distance from the stop to the school.
    private final String basis; // How the route was matched to the school.

    public SchoolSpecial(String schoolName, String board, String route,
                         String headsign, String stop, int metres, String basis) {

        this.schoolName = schoolName;
        this.board = board;
        this.route = route;
        this.headsign = headsign;
        this.stop = stop;
        this.metres = metres;
        this.basis = basis;
    }

    public String getSchoolName() {
        return schoolName;
    }

    public String getBoard() {
        return board;
    }

    public String getRoute() {
        return route;
    }

    public String getHeadsign() {
        return headsign;
    }

    public String getStop() {
        return stop;
    }

    public int getMetres() {
        return metres;
    }

    public String getBasis() {
        return basis;
    }

    // Two rows are the same special if everything except the time matches.
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SchoolSpecial other)) {
            return false;
        }
        return metres == other.metres
                && schoolName.equals(other.schoolName)
                && route.equals(other.route)
                && headsign.equals(other.headsign)
                && stop.equals(other.stop);
    }

    @Override
    public int hashCode() {
        return Objects.hash(schoolName, route, headsign, stop, metres);
    }

    @Override
    public String toString() {
        return "Route " + route + " (" + headsign + ")";
    }
}
