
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

public class SchoolDataLoader {

    public static List<School> loadSchools() throws IOException {

        Path filePath = Path.of(
                System.getProperty("user.dir"),
                "data",
                "edmonton_schools.csv"
        );

        List<School> schools = new ArrayList<>();

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .get();

        try (Reader reader = Files.newBufferedReader(
                filePath, StandardCharsets.UTF_8)) {

            // Remove UTF-8 BOM if present.
            reader.mark(1);
            if (reader.read() != '\uFEFF') {
                reader.reset();
            }

            try (CSVParser parser = CSVParser.parse(reader, format)) {

                for (CSVRecord record : parser) {

                    try {
                        String name = record.get("School Name").trim();
                        String type = record.get("School Type").trim();
                        String grades = record.get("Grades").trim();
                        String address = record.get("School Address").trim();
                        String postalCode = record.get("School Postal Code").trim();

                        double latitude = Double.parseDouble(
                                record.get("Latitude").trim()
                        );

                        double longitude = Double.parseDouble(
                                record.get("Longitude").trim()
                        );

                        schools.add(new School(
                                name, type, grades, address,
                                postalCode, latitude, longitude
                        ));

                    } catch (NumberFormatException e) {
                        throw new IOException(
                                "Invalid coordinates in CSV record: "
                                        + record.getRecordNumber(), e
                        );
                    }
                }
            }
        }

        return schools;
    }
}