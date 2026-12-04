package com.schoolnavigation;

import java.util.Set;

// School type filter shown in the left sidebar.
// Groups the Edmonton school type codes into the options a family looks for.
public enum SchoolCategory {

    ALL("All Schools", "school"),
    ELEMENTARY("Elementary (K to Gr 9)", "elementary school", "EL", "EJ"),
    HIGH_SCHOOL("High School (Gr 7 to 12)", "high school", "JR", "JS", "SR", "EJS"),
    SPECIAL("Special Ed / Programs", "special ed / program school", "SP");

    private final String label;
    private final String singularName;
    private final Set<String> typeCodes;

    SchoolCategory(String label, String singularName, String... typeCodes) {
        this.label = label;
        this.singularName = singularName;
        this.typeCodes = Set.of(typeCodes);
    }

    // For sentences without a count, e.g. "No high schools in Strathcona".
    public String getPluralName() {
        return singularName + "s";
    }

    // "1 high school", "3 high schools".
    public String countText(int count) {
        return count + " " + (count == 1 ? singularName : getPluralName());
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
