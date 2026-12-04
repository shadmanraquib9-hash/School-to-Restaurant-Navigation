package com.schoolnavigation;

import java.util.List;
import java.util.Set;

/**
 * Data Access Object for Edmonton property assessment data.
 *
 * The rest of the application only uses this interface, so the data can come
 * from a local CSV file (FileCsvPaDAO) or the Edmonton Open Data Portal API
 * (ApiCsvPaDAO) without changing any client code.
 */
public interface PropertyAssessmentDAO {

    // Null if no property has that account number.
    PropertyAssessment getByAccountNumber(int accountNumber);

    // Every property. Slow through the API (440,000 rows); see ApiCsvPaDAO.downloadAll.
    List<PropertyAssessment> getAllData();

    // One page of properties, ordered by account number.
    List<PropertyAssessment> getData(int limit, int offset);

    // Case-insensitive exact neighbourhood name, e.g. "Strathcona".
    List<PropertyAssessment> getByNeighbourhood(String neighbourhood);

    // Case-insensitive exact class, e.g. "Residential".
    List<PropertyAssessment> getByAssessmentClass(String assessmentClass);

    Set<String> getAssessmentClasses();

    // Properties whose "house number + street name" contains the text, case-insensitive.
    List<PropertyAssessment> getByAddress(String address);

    // Inclusive range. Empty when the source has no assessed values (the sample CSV).
    List<PropertyAssessment> getByAssessedValue(int minValue, int maxValue);
}
