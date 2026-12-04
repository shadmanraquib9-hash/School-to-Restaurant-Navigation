package com.schoolnavigation;

import java.util.Set;

// School type filter shown in the left sidebar.
// Groups the Edmonton school type codes into the options a family looks for.
public enum SchoolCategory {

    ALL("All Schools", "schools"),
    ELEMENTARY("Elementary (K to Gr 9)", "elementary schools", "EL", "EJ"),
    HIGH_SCHOOL("High School (Gr 7 to 12)", "high schools", "JR", "JS", "SR", "EJS"),
    SPECIAL("Special Ed / Programs", "special ed / program schools", "SP");

    private final String label;
    private final String pluralName;
    private final Set<String> typeCodes;

    SchoolCategory(String label, String pluralName, String... typeCodes) {
        this.label = label;
        this.pluralName = pluralName;
        this.typeCodes = Set.of(typeCodes);
    }

    // For sentences, e.g. "3 high schools in Strathcona".
    public String getPluralName() {
        return pluralName;
    }

    public boolean matches(School school) {
        return this == ALL || typeCodes.contains(school.getType().trim().toUpperCase());
    }

    // Plain-language meaning of a school type code, for the School Information panel.
    public static String describeType(String typeCode) {
        return switch (typeCode.trim().toUpperCase()) {
            case "EL" -> "Elementary";
            case "EJ" -> "Elementary and Junior High";
            case "JR" -> "Junior High";
            case "JS" -> "Junior and Senior High";
            case "SR" -> "Senior High";
            case "EJS" -> "Kindergarten to Grade 12";
            case "SP" -> "Special Program";
            default -> typeCode;
        };
    }

    @Override
    public String toString() {
        return label;
    }
}
