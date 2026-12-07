
package com.schoolnavigation;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class RestaurantDataLoader {

    // Reads restaurant.csv from the working directory and returns its rows as a list of Restaurant objects; rows with a blank name or out-of-range coordinates are skipped, and unparseable coordinates throw an IOException.
    public static List<Restaurant> loadRestaurants()
            throws IOException {

        Path filePath = Path.of(System.getProperty("user.dir"), "data", "restaurant.csv");

        List<Restaurant> restaurants = new ArrayList<>();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .get();

        try (Reader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            reader.mark(1);
            if (reader.read() != '\uFEFF') {
                reader.reset();
            }

            try (CSVParser parser = CSVParser.parse(reader, format)) {
                for (CSVRecord record : parser) {
                    try {
                        String name = record.get("Business Name").trim();
                        String address = record.get("Business Address").trim();
                        String neighbourhood = record.get("Neighbourhood").trim();
                        String ward = record.get("Ward").trim();

                        double latitude = Double.parseDouble(record.get("Latitude").trim());
                        double longitude = Double.parseDouble(record.get("Longitude").trim());
                        if (name.isEmpty()
                                || !Double.isFinite(latitude)
                                || !Double.isFinite(longitude)
                                || latitude < -90 || latitude > 90
                                || longitude < -180 || longitude > 180) {
                            continue;
                        }
                        restaurants.add(new Restaurant(
                                name,
                                address,
                                neighbourhood,
                                ward,
                                latitude,
                                longitude
                        ));
                    } catch (NumberFormatException e) {
                        throw new IOException("Invalid restaurant coordinates in CSV record: " + record.getRecordNumber(), e);
                    }
                }
            }
        }
        return restaurants;
    }
}
