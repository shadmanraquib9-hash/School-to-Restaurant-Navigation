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
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SchoolSpecialDataLoader {

    // Loads school special bus routes, grouped by school name.
    // Rows that differ only by time are merged, since times are not used.
    public static Map<String, List<SchoolSpecial>> loadSchoolSpecials() throws IOException {

        Path filePath = Path.of(System.getProperty("user.dir"), "data", "school_specials.csv");

        // LinkedHashSet removes duplicate rows while keeping file order.
        Set<SchoolSpecial> specials = new LinkedHashSet<>();

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .get();

        try (Reader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            // Remove UTF-8 BOM if present.
            reader.mark(1);
            if (reader.read() != '﻿') {
                reader.reset();
            }

            try (CSVParser parser = CSVParser.parse(reader, format)) {
                for (CSVRecord record : parser) {
                    try {
                        String school = record.get("school").trim();
                        String board = record.get("board").trim();
                        String route = record.get("route").trim();
                        String headsign = record.get("headsign").trim();
                        String stop = record.get("stop").trim();
                        String basis = record.get("basis").trim();
                        int metres = (int) Math.round(Double.parseDouble(record.get("metres").trim()));

                        if (school.isEmpty() || route.isEmpty()) {
                            continue;
                        }

                        specials.add(new SchoolSpecial(
                                school, board, route, headsign, stop, metres, basis
                        ));
                    } catch (NumberFormatException e) {
                        throw new IOException("Invalid stop distance in CSV record: " + record.getRecordNumber(), e);
                    }
                }
            }
        }

        Map<String, List<SchoolSpecial>> bySchool = new HashMap<>();
        for (SchoolSpecial special : specials) {
            bySchool.computeIfAbsent(special.getSchoolName(), k -> new ArrayList<>()).add(special);
        }

        // Closest stop first, then by route number.
        for (List<SchoolSpecial> list : bySchool.values()) {
            list.sort(Comparator.comparingInt(SchoolSpecial::getMetres)
                    .thenComparing(SchoolSpecial::getRoute));
        }

        return bySchool;
    }
}
