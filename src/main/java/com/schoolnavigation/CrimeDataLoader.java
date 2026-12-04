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

public class CrimeDataLoader {

    public static List<Crime> loadCrimes() throws IOException {

        Path filePath = Path.of(
                System.getProperty("user.dir"),
                "data",
                "crime.csv"
        );

        List<Crime> crimes = new ArrayList<>();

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
                        String category = record.get("Occurrence_Category").trim();
                        String group = record.get("Occurrence_Group").trim();
                        String typeGroup = record.get("Occurrence_Type_Group").trim();
                        String intersection = record.get("Intersection").trim();
                        String reportedYear = record.get("Reported_Year").trim();

                        double x = Double.parseDouble(record.get("x").trim());
                        double y = Double.parseDouble(record.get("y").trim());

                        crimes.add(new Crime(
                                category,
                                group,
                                typeGroup,
                                intersection,
                                reportedYear,
                                x,
                                y
                        ));

                    } catch (NumberFormatException e) {
                        throw new IOException(
                                "Invalid crime coordinates in CSV record: "
                                        + record.getRecordNumber(),
                                e
                        );
                    }
                }
            }
        }

        return crimes;
    }
}