package com.schoolnavigation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Links schools, restaurants and property addresses by neighbourhood.
 *
 * The school dataset has no neighbourhood column, so each school is given the
 * neighbourhood of the nearest property or restaurant location (which do have
 * one). With the full property dataset (about 440,000 properties) this is
 * accurate; a school right on a neighbourhood border may still be placed in
 * the neighbouring one.
 */
public class NeighbourhoodDirectory {

    // One search suggestion: either a whole neighbourhood or a property address.
    public record SearchResult(String label, String neighbourhood, PropertyAssessment property) {
        public boolean isAddress() {
            return property != null;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private record LabelledPoint(double latitude, double longitude, String neighbourhood) {}

    // One searchable address (normalised text) and a property at that address.
    private record AddressEntry(String key, PropertyAssessment property) {}

    // Below this many properties the data is a sparse sample (see findNeighbourhood).
    private static final int SPARSE_DATA_LIMIT = 50_000;
    private static final double NAMESAKE_MAX_DISTANCE_M = 1100;

    private final List<School> schools;
    private final List<Restaurant> restaurants;
    private final int propertyCount;

    private final Map<School, String> schoolNeighbourhoods = new HashMap<>();
    private final Map<String, double[]> centres = new HashMap<>();
    private final Set<String> neighbourhoods = new TreeSet<>();
    private final List<AddressEntry> addresses = new ArrayList<>();

    public NeighbourhoodDirectory(List<School> schools,
                                  List<Restaurant> restaurants,
                                  List<PropertyAssessment> properties) {
        this.schools = schools;
        this.restaurants = restaurants;
        this.propertyCount = properties.size();

        List<LabelledPoint> points = new ArrayList<>();
        Map<String, AddressEntry> uniqueAddresses = new LinkedHashMap<>();
        for (PropertyAssessment property : properties) {
            points.add(new LabelledPoint(property.getLatitude(), property.getLongitude(),
                    key(property.getNeighbourhood())));
            // Apartments share one street address; keep the first suite.
            // Properties without a street address (parking stalls etc.) are not searchable.
            if (!property.getStreetName().isEmpty()) {
                String addressKey = key(property.getAddress());
                uniqueAddresses.putIfAbsent(addressKey, new AddressEntry(addressKey, property));
            }
        }
        addresses.addAll(uniqueAddresses.values());

        for (Restaurant restaurant : restaurants) {
            if (!key(restaurant.getNeighbourhood()).isEmpty()) {
                points.add(new LabelledPoint(restaurant.getLatitude(), restaurant.getLongitude(),
                        key(restaurant.getNeighbourhood())));
            }
        }

        // Neighbourhood centre = average of its known locations.
        Map<String, double[]> sums = new HashMap<>();
        for (LabelledPoint point : points) {
            double[] sum = sums.computeIfAbsent(point.neighbourhood(), k -> new double[3]);
            sum[0] += point.latitude();
            sum[1] += point.longitude();
            sum[2]++;
        }
        for (Map.Entry<String, double[]> entry : sums.entrySet()) {
            double[] sum = entry.getValue();
            centres.put(entry.getKey(), new double[]{sum[0] / sum[2], sum[1] / sum[2]});
            neighbourhoods.add(entry.getKey());
        }

        boolean sparse = propertyCount < SPARSE_DATA_LIMIT;
        for (School school : schools) {
            String neighbourhood = findNeighbourhood(school, points, sparse);
            if (neighbourhood != null) {
                schoolNeighbourhoods.put(school, neighbourhood);
            }
        }
    }

    // Number of properties behind this directory (sample file or full dataset).
    public int getPropertyCount() {
        return propertyCount;
    }

    // Number of distinct searchable street addresses.
    public int getAddressCount() {
        return addresses.size();
    }

    // The neighbourhood of the nearest labelled location.
    // With sparse sample data, a school named after a neighbourhood (e.g. "Lansdowne")
    // goes to that neighbourhood when it has a known location close by, because the
    // nearest sample point is often in the next neighbourhood over.
    private static String findNeighbourhood(School school, List<LabelledPoint> points, boolean sparse) {
        double latitude = school.getLatitude();
        double longitude = school.getLongitude();
        double lonScale = Math.cos(Math.toRadians(latitude));
        String namesake = key(school.getName());

        // Squared flat-earth distance is enough to compare nearby points, and much
        // faster than the full formula across 440,000 properties.
        LabelledPoint nearest = null;
        double nearestScore = Double.MAX_VALUE;
        double namesakeScore = Double.MAX_VALUE;

        for (LabelledPoint point : points) {
            double dLat = point.latitude() - latitude;
            double dLon = (point.longitude() - longitude) * lonScale;
            double score = dLat * dLat + dLon * dLon;
            if (score < nearestScore) {
                nearest = point;
                nearestScore = score;
            }
            if (sparse && score < namesakeScore && point.neighbourhood().equals(namesake)) {
                namesakeScore = score;
            }
        }

        double metresPerDegree = 111_320;
        if (sparse && Math.sqrt(namesakeScore) * metresPerDegree <= NAMESAKE_MAX_DISTANCE_M) {
            return namesake;
        }
        return nearest == null ? null : nearest.neighbourhood();
    }

    // ---------------- SEARCH ----------------

    // Neighbourhood names first, then property addresses. Case-insensitive.
    // Matches at the start of a name or address rank above matches inside it.
    public List<SearchResult> search(String query, int limit) {
        String text = key(query);
        List<SearchResult> results = new ArrayList<>();
        if (text.isEmpty()) {
            return results;
        }

        List<String> startsWith = new ArrayList<>();
        List<String> contains = new ArrayList<>();
        for (String neighbourhood : neighbourhoods) {
            if (neighbourhood.startsWith(text)) {
                startsWith.add(neighbourhood);
            } else if (neighbourhood.contains(text)) {
                contains.add(neighbourhood);
            }
        }
        for (String neighbourhood : concat(startsWith, contains)) {
            if (results.size() == limit) {
                return results;
            }
            results.add(new SearchResult(displayName(neighbourhood) + " (neighbourhood)", neighbourhood, null));
        }

        addAddressMatches(results, limit, entry -> entry.key().startsWith(text));
        addAddressMatches(results, limit, entry -> !entry.key().startsWith(text) && entry.key().contains(text));
        return results;
    }

    private void addAddressMatches(List<SearchResult> results, int limit,
                                   java.util.function.Predicate<AddressEntry> matches) {
        for (AddressEntry entry : addresses) {
            if (results.size() == limit) {
                return;
            }
            if (matches.test(entry)) {
                PropertyAssessment property = entry.property();
                results.add(new SearchResult(
                        property.getAddress() + " - " + displayName(property.getNeighbourhood()),
                        key(property.getNeighbourhood()),
                        property));
            }
        }
    }

    // Best single match for typed text (used when Enter is pressed).
    public SearchResult resolve(String query) {
        String text = key(query);
        if (neighbourhoods.contains(text)) {
            return new SearchResult(displayName(text) + " (neighbourhood)", text, null);
        }
        for (AddressEntry entry : addresses) {
            if (entry.key().equals(text)) {
                PropertyAssessment property = entry.property();
                return new SearchResult(property.getAddress(), key(property.getNeighbourhood()), property);
            }
        }
        List<SearchResult> results = search(query, 1);
        return results.isEmpty() ? null : results.get(0);
    }

    // ---------------- LOOKUPS ----------------

    public String neighbourhoodOf(School school) {
        return schoolNeighbourhoods.get(school);
    }

    // Schools matching the category; neighbourhood null means the whole city.
    public List<School> schoolsIn(String neighbourhood, SchoolCategory category) {
        return schools.stream()
                .filter(category::matches)
                .filter(school -> neighbourhood == null
                        || neighbourhood.equals(schoolNeighbourhoods.get(school)))
                .sorted(Comparator.comparing(School::getName))
                .toList();
    }

    public List<Restaurant> restaurantsIn(String neighbourhood) {
        return restaurants.stream()
                .filter(restaurant -> key(restaurant.getNeighbourhood()).equals(neighbourhood))
                .toList();
    }

    public List<School> nearestSchools(double latitude, double longitude,
                                       SchoolCategory category, int count) {
        return schools.stream()
                .filter(category::matches)
                .sorted(Comparator.comparingDouble(school -> distanceMeters(
                        latitude, longitude, school.getLatitude(), school.getLongitude())))
                .limit(count)
                .toList();
    }

    // {latitude, longitude}, or null if the neighbourhood is unknown.
    public double[] centreOf(String neighbourhood) {
        return centres.get(neighbourhood);
    }

    // ---------------- HELPERS ----------------

    // Normalised neighbourhood key: upper case, single spaces.
    public static String key(String name) {
        if (name == null) {
            return "";
        }
        return name.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    // "WINDSOR PARK" -> "Windsor Park"
    public static String displayName(String name) {
        StringBuilder result = new StringBuilder();
        for (String word : key(name).toLowerCase(Locale.ROOT).split(" ")) {
            if (word.isEmpty()) {
                continue;
            }
            if (!result.isEmpty()) {
                result.append(' ');
            }
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return result.toString();
    }

    public static double distanceMeters(double lat1, double lon1, double lat2, double lon2) {
        final double EARTH_RADIUS = 6371000;
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        return EARTH_RADIUS * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    // "850 m" or "1.4 km"
    public static String formatDistance(double meters) {
        return meters < 1000
                ? Math.round(meters / 10) * 10 + " m"
                : String.format(Locale.ROOT, "%.1f km", meters / 1000);
    }

    private static List<String> concat(List<String> first, List<String> second) {
        List<String> all = new ArrayList<>(first);
        all.addAll(second);
        return all;
    }
}
