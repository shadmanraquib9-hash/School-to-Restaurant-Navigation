package com.schoolnavigation;

// One property from the City of Edmonton property assessment dataset
// (https://data.edmonton.ca/resource/q7d6-ambg). Used to look up which
// neighbourhood an address belongs to.
public class PropertyAssessment {

    private final int accountNumber;
    private final String suite;
    private final String houseNumber;
    private final String streetName;
    private final String neighbourhood;
    private final String ward;
    private final String assessmentClass; // The dataset's "tax_class" column.
    private final long assessedValue;     // 0 when the data source does not include it.
    private final double latitude;
    private final double longitude;

    public PropertyAssessment(int accountNumber, String suite, String houseNumber,
                              String streetName, String neighbourhood, String ward,
                              String assessmentClass, long assessedValue,
                              double latitude, double longitude) {

        this.accountNumber = accountNumber;
        this.suite = suite;
        this.houseNumber = houseNumber;
        this.streetName = streetName;
        this.neighbourhood = neighbourhood;
        this.ward = ward;
        this.assessmentClass = assessmentClass;
        this.assessedValue = assessedValue;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public int getAccountNumber() {
        return accountNumber;
    }

    public String getSuite() {
        return suite;
    }

    public String getHouseNumber() {
        return houseNumber;
    }

    public String getStreetName() {
        return streetName;
    }

    // Street address without the suite, e.g. "507 ALBANY WAY NW".
    public String getAddress() {
        return (houseNumber + " " + streetName).trim();
    }

    public String getNeighbourhood() {
        return neighbourhood;
    }

    public String getWard() {
        return ward;
    }

    public String getAssessmentClass() {
        return assessmentClass;
    }

    public long getAssessedValue() {
        return assessedValue;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    @Override
    public String toString() {
        return accountNumber + ", " + (suite.isEmpty() ? "" : suite + " ") + getAddress()
                + (assessedValue > 0 ? ", $" + assessedValue : "");
    }
}
