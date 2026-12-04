package com.schoolnavigation;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Turns property assessment CSV into PropertyAssessment objects.
 * Shared by FileCsvPaDAO and ApiCsvPaDAO.
 *
 * Accepts both header styles: the portal's file export ("Account Number",
 * "Tax Class") and the API ("account_number", "tax_class"). Columns that are
 * missing (e.g. assessed value in the sample file) get empty / zero values.
 */
class PropertyCsvParser {

    private PropertyCsvParser() {
    }

    static List<PropertyAssessment> parse(Reader reader) throws IOException {

        List<PropertyAssessment> properties = new ArrayList<>();

        // Neighbourhood, ward and class names repeat on thousands of rows: share one copy.
        Map<String, String> pool = new HashMap<>();

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .get();

        try (CSVParser parser = CSVParser.parse(reader, format)) {

            // "Account Number" and "account_number" both become "account_number".
            Map<String, String> columns = new HashMap<>();
            for (String header : parser.getHeaderNames()) {
                String normalised = header.replace("﻿", "").trim()
                        .toLowerCase(Locale.ROOT).replace(' ', '_');
                columns.put(normalised, header);
            }

            for (CSVRecord record : parser) {
                try {
                    String latitudeText = value(record, columns, "latitude");
                    String longitudeText = value(record, columns, "longitude");
                    String neighbourhood = value(record, columns, "neighbourhood");
                    String streetName = value(record, columns, "street_name");

                    // Rows without a street address (e.g. parking stalls) are kept:
                    // they are real properties and still belong to a neighbourhood.
                    if (latitudeText.isEmpty() || longitudeText.isEmpty() || neighbourhood.isEmpty()) {
                        continue;
                    }

                    double latitude = Double.parseDouble(latitudeText);
                    double longitude = Double.parseDouble(longitudeText);

                    if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                            || latitude < -90 || latitude > 90
                            || longitude < -180 || longitude > 180) {
                        continue;
                    }

                    String assessedValue = value(record, columns, "assessed_value");

                    properties.add(new PropertyAssessment(
                            Integer.parseInt(value(record, columns, "account_number")),
                            value(record, columns, "suite"),
                            value(record, columns, "house_number"),
                            pooled(pool, streetName),
                            pooled(pool, neighbourhood),
                            pooled(pool, value(record, columns, "ward")),
                            pooled(pool, value(record, columns, "tax_class")),
                            assessedValue.isEmpty() ? 0 : (long) Double.parseDouble(assessedValue),
                            latitude,
                            longitude
                    ));
                } catch (NumberFormatException e) {
                    throw new IOException("Invalid number in property CSV record: " + record.getRecordNumber(), e);
                }
            }
        }
        return properties;
    }

    private static String value(CSVRecord record, Map<String, String> columns, String column) {
        String header = columns.get(column);
        if (header == null || !record.isSet(header)) {
            return "";
        }
        return record.get(header).trim();
    }

    private static String pooled(Map<String, String> pool, String text) {
        return pool.computeIfAbsent(text, t -> t);
    }
}
