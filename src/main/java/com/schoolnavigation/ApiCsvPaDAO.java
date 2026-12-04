package com.schoolnavigation;

import java.io.IOException;
import java.io.StringReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Property assessment data from the Edmonton Open Data Portal API (Socrata SODA),
 * returned as CSV.
 *
 * - SODA3 (POST, JSON body) when an app token is given. SODA3 requires one:
 *   set the SOCRATA_APP_TOKEN environment variable.
 * - SODA2 (GET) otherwise. It needs no token, but is throttled more.
 *
 * Every query is written once in SoQL and sent the same way to either version.
 * Each call takes a few seconds, and getAllData about a minute, so the app
 * downloads the full dataset once with downloadAll and then reads it with
 * FileCsvPaDAO.
 */
public class ApiCsvPaDAO implements PropertyAssessmentDAO {

    public static final String DATASET_ID = "q7d6-ambg";
    private static final String BASE_URL = "https://data.edmonton.ca";

    // Only the columns the application uses; the full table has 19.
    private static final String COLUMNS = "account_number, suite, house_number, street_name, "
            + "neighbourhood, ward, tax_class, assessed_value, latitude, longitude";

    // Larger than the dataset (about 440,000 rows), so "all" really means all.
    private static final int NO_LIMIT = 1_000_000;

    private final String datasetId;
    private final String appToken;
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    // Edmonton property assessment dataset; token from SOCRATA_APP_TOKEN if set.
    public ApiCsvPaDAO() {
        this(DATASET_ID, System.getenv("SOCRATA_APP_TOKEN"));
    }

    public ApiCsvPaDAO(String datasetId, String appToken) {
        this.datasetId = datasetId;
        this.appToken = appToken == null ? "" : appToken.trim();
    }

    public boolean usesSoda3() {
        return !appToken.isEmpty();
    }

    // ---------------- DAO METHODS ----------------

    @Override
    public PropertyAssessment getByAccountNumber(int accountNumber) {
        List<PropertyAssessment> results = query(
                "WHERE account_number = '" + accountNumber + "' LIMIT 1");
        return results.isEmpty() ? null : results.getFirst();
    }

    @Override
    public List<PropertyAssessment> getAllData() {
        return query("ORDER BY account_number LIMIT " + NO_LIMIT);
    }

    @Override
    public List<PropertyAssessment> getData(int limit, int offset) {
        return query("ORDER BY account_number LIMIT " + Math.max(0, limit)
                + " OFFSET " + Math.max(0, offset));
    }

    @Override
    public List<PropertyAssessment> getByNeighbourhood(String neighbourhood) {
        return query("WHERE upper(neighbourhood) = " + literal(neighbourhood.trim().toUpperCase(Locale.ROOT))
                + " ORDER BY account_number LIMIT " + NO_LIMIT);
    }

    @Override
    public List<PropertyAssessment> getByAssessmentClass(String assessmentClass) {
        return query("WHERE upper(tax_class) = " + literal(assessmentClass.trim().toUpperCase(Locale.ROOT))
                + " ORDER BY account_number LIMIT " + NO_LIMIT);
    }

    @Override
    public Set<String> getAssessmentClasses() {
        Set<String> classes = new TreeSet<>();
        try {
            String csv = send("SELECT tax_class GROUP BY tax_class LIMIT 1000");
            // One value per line after the header, each in quotes.
            csv.lines().skip(1)
                    .map(line -> line.replace("\"", "").trim())
                    .filter(line -> !line.isEmpty())
                    .forEach(classes::add);
        } catch (IOException e) {
            e.printStackTrace();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return classes;
    }

    @Override
    public List<PropertyAssessment> getByAddress(String address) {
        // % and _ are LIKE wildcards; drop them from user input.
        String text = address.trim().toUpperCase(Locale.ROOT).replace("%", "").replace("_", "");
        return query("WHERE upper(house_number || ' ' || street_name) LIKE " + literal("%" + text + "%")
                + " ORDER BY account_number LIMIT " + NO_LIMIT);
    }

    @Override
    public List<PropertyAssessment> getByAssessedValue(int minValue, int maxValue) {
        return query("WHERE assessed_value::number BETWEEN " + minValue + " AND " + maxValue
                + " ORDER BY assessed_value::number LIMIT " + NO_LIMIT);
    }

    // ---------------- DOWNLOAD ----------------

    /**
     * Saves the whole dataset (application columns only) as a CSV file that
     * FileCsvPaDAO can read. Writes to a temporary file first, so an
     * interrupted download never leaves a half-written file behind.
     */
    public void downloadAll(Path target) throws IOException, InterruptedException {
        Path partial = target.resolveSibling(target.getFileName() + ".part");
        HttpRequest request = buildRequest(
                "SELECT " + COLUMNS + " ORDER BY account_number LIMIT " + NO_LIMIT,
                Duration.ofMinutes(10));
        try {
            HttpResponse<Path> response = client.send(request, HttpResponse.BodyHandlers.ofFile(partial));
            if (response.statusCode() != 200) {
                throw new IOException("Open Data Portal returned HTTP " + response.statusCode()
                        + ": " + readStart(partial));
            }
            Files.move(partial, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(partial);
        }
    }

    // ---------------- HTTP ----------------

    // Runs "SELECT <columns> <clauses>" and parses the rows. Empty list on failure.
    private List<PropertyAssessment> query(String clauses) {
        try {
            String csv = send("SELECT " + COLUMNS + " " + clauses);
            return PropertyCsvParser.parse(new StringReader(csv));
        } catch (IOException e) {
            e.printStackTrace();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return List.of();
    }

    private String send(String soql) throws IOException, InterruptedException {
        HttpResponse<String> response = client.send(
                buildRequest(soql, Duration.ofSeconds(90)),
                HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            String body = response.body();
            throw new IOException("Open Data Portal returned HTTP " + response.statusCode() + ": "
                    + body.substring(0, Math.min(300, body.length())));
        }
        return response.body();
    }

    private HttpRequest buildRequest(String soql, Duration timeout) {
        if (usesSoda3()) {
            // SODA3: POST the SoQL in a JSON body, authenticated with the app token.
            String body = "{ \"query\": \"" + jsonEscape(soql) + "\" }";
            return HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + "/api/v3/views/" + datasetId + "/query.csv"))
                    .timeout(timeout)
                    .header("X-App-Token", appToken)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
        }

        // SODA2: GET with the whole SoQL query URL-encoded in $query.
        return HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/resource/" + datasetId + ".csv?$query="
                        + URLEncoder.encode(soql, StandardCharsets.UTF_8)))
                .timeout(timeout)
                .GET()
                .build();
    }

    // SoQL string literal: single quotes, with embedded quotes doubled.
    private static String literal(String text) {
        return "'" + text.replace("'", "''") + "'";
    }

    private static String jsonEscape(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String readStart(Path file) {
        try {
            String text = Files.readString(file);
            return text.substring(0, Math.min(300, text.length()));
        } catch (IOException e) {
            return "(no response body)";
        }
    }
}
