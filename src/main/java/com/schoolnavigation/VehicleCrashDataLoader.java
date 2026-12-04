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

public class VehicleCrashDataLoader {

    public static List<VehicleCrash> loadCrashes() throws IOException {

        Path filePath = Path.of(
                System.getProperty("user.dir"),
                "data",
                "vehicle_crash.csv"
        );

        List<VehicleCrash> crashes = new ArrayList<>();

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
                        String locationType =
                                record.get("LOCATION TYPE").trim();

                        String locationDescription =
                                record.get("LOCATION DESCRIPTION").trim();

                        int collisionCount = Integer.parseInt(
                                record.get("COLLISION COUNT").trim()
                        );

                        double x = Double.parseDouble(
                                record.get("X").trim()
                        );

                        double y = Double.parseDouble(
                                record.get("Y").trim()
                        );

                        VehicleCrash crash = new VehicleCrash(
                                "All Years",
                                locationType,
                                locationDescription,
                                collisionCount
                        );

                        crash.setCoordinates(x, y);

                        crashes.add(crash);

                    } catch (NumberFormatException e) {
                        throw new IOException(
                                "Invalid numeric value in CSV record: "
                                        + record.getRecordNumber(), e
                        );
                    }
                }
            }
        }

        return crashes;
    }
}

