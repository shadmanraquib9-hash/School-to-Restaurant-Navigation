package com.schoolnavigation;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

// Property assessment data from a CSV file, held in memory.
public class FileCsvPaDAO implements PropertyAssessmentDAO {

    private final List<PropertyAssessment> properties;

    public FileCsvPaDAO(Path csvFile) throws IOException {
        try (Reader reader = Files.newBufferedReader(csvFile, StandardCharsets.UTF_8)) {
            this.properties = PropertyCsvParser.parse(reader);
        }
    }

    @Override
    public PropertyAssessment getByAccountNumber(int accountNumber) {
        for (PropertyAssessment property : properties) {
            if (property.getAccountNumber() == accountNumber) {
                return property;
            }
        }
        return null;
    }

    @Override
    public List<PropertyAssessment> getAllData() {
        return List.copyOf(properties);
    }

    @Override
    public List<PropertyAssessment> getData(int limit, int offset) {
        return properties.stream()
                .sorted((a, b) -> Integer.compare(a.getAccountNumber(), b.getAccountNumber()))
                .skip(Math.max(0, offset))
                .limit(Math.max(0, limit))
                .toList();
    }

    @Override
    public List<PropertyAssessment> getByNeighbourhood(String neighbourhood) {
        return filter(p -> p.getNeighbourhood().equalsIgnoreCase(neighbourhood.trim()));
    }

    @Override
    public List<PropertyAssessment> getByAssessmentClass(String assessmentClass) {
        return filter(p -> p.getAssessmentClass().equalsIgnoreCase(assessmentClass.trim()));
    }

    @Override
    public Set<String> getAssessmentClasses() {
        Set<String> classes = new TreeSet<>();
        for (PropertyAssessment property : properties) {
            if (!property.getAssessmentClass().isEmpty()) {
                classes.add(property.getAssessmentClass());
            }
        }
        return classes;
    }

    @Override
    public List<PropertyAssessment> getByAddress(String address) {
        String text = address.trim().toUpperCase(Locale.ROOT);
        return filter(p -> p.getAddress().toUpperCase(Locale.ROOT).contains(text));
    }

    @Override
    public List<PropertyAssessment> getByAssessedValue(int minValue, int maxValue) {
        return filter(p -> p.getAssessedValue() > 0
                && p.getAssessedValue() >= minValue
                && p.getAssessedValue() <= maxValue);
    }

    private List<PropertyAssessment> filter(Predicate<PropertyAssessment> condition) {
        List<PropertyAssessment> results = new ArrayList<>();
        for (PropertyAssessment property : properties) {
            if (condition.test(property)) {
                results.add(property);
            }
        }
        return results;
    }
}
