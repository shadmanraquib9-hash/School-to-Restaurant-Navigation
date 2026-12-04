package com.schoolnavigation;

import com.esri.arcgisruntime.ArcGISRuntimeEnvironment;
import com.esri.arcgisruntime.geometry.Point;
import com.esri.arcgisruntime.geometry.SpatialReferences;
import com.esri.arcgisruntime.mapping.ArcGISMap;
import com.esri.arcgisruntime.mapping.BasemapStyle;
import com.esri.arcgisruntime.mapping.Viewpoint;
import com.esri.arcgisruntime.mapping.view.Graphic;
import com.esri.arcgisruntime.mapping.view.GraphicsOverlay;
import com.esri.arcgisruntime.mapping.view.MapView;
import com.esri.arcgisruntime.symbology.SimpleMarkerSymbol;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.scene.paint.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import com.esri.arcgisruntime.symbology.SimpleLineSymbol;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.control.TextField;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.geometry.Side;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import com.esri.arcgisruntime.geometry.Multipoint;
import com.esri.arcgisruntime.geometry.PointCollection;

public class Main extends Application {

    private MapView mapView;
    private GraphicsOverlay schoolOverlay;
    private GraphicsOverlay crimeOverlay;
    private Label statusLabel;
    private Label selectedSchoolLabel;
    private Label restaurantLabel;
    private GraphicsOverlay crimeHeatmapOverlay;
    private ComboBox<String> heatmapSelector;
    private StackPane mapContainer;
    private GraphicsOverlay restaurantOverlay;
    private GraphicsOverlay routeOverlay;
    private List<Crime> crimes = new ArrayList<>();
    private School selectedSchool;
    private Restaurant selectedRestaurant;
    private Button walkingRouteButton;
    private Button findSaferRouteButton;
    private List<Restaurant> restaurants = new ArrayList<>();
    private CheckBox restaurantCheck;
    private Map<String, List<SchoolSpecial>> schoolSpecials = new HashMap<>();

    // Neighbourhood search and school type filter.
    private ComboBox<School> schoolSelector;
    private TextField searchField;
    private ComboBox<SchoolCategory> categorySelector;
    private ContextMenu searchSuggestions;
    private boolean updatingSearchText = false;
    private GraphicsOverlay searchOverlay;
    private NeighbourhoodDirectory neighbourhoodDirectory;
    private String activeNeighbourhood;  // Normalised key, null when no search is active.
    private PropertyAssessment searchedProperty; // Set when an address (not a neighbourhood) was searched.
    private List<School> allSchools = List.of();

    // Property data: the small sample shipped in data/ is used at once; the full
    // dataset is downloaded from the Edmonton Open Data Portal on first run and
    // saved here, then loaded on every later start.
    private static final Path SAMPLE_PROPERTY_FILE =
            Path.of(System.getProperty("user.dir"), "data", "Property_Assessment_Data_2026.csv");
    private static final Path FULL_PROPERTY_FILE =
            Path.of(System.getProperty("user.dir"), "data", "property_assessment_full.csv");


    @Override
    public void start(Stage stage) {
        // ---------------- MAIN LAYOUT ----------------
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #f3f6fa;");
        statusLabel = new Label("Initializing application...");
        // ---------------- TOP HEADER ----------------
        Label title = new Label("School to Restaurant Navigation");
        title.setStyle(
                "-fx-font-size: 23px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: white;"
        );

        Label subtitle = new Label("Edmonton School, Safety and Food Finder");
        subtitle.setStyle("-fx-text-fill: #dbeafe;" + "-fx-font-size: 12px;");

        VBox headerText = new VBox(4, title, subtitle);

        HBox header = new HBox(headerText);

        header.setPadding(new Insets(18, 25, 18, 25));
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-background-color: #1e3a5f;");

        root.setTop(header);

        // ---------------- LEFT SIDEBAR ----------------

        Label schoolHeading = new Label("Select School");

        schoolHeading.setStyle("-fx-font-size: 17px;" + "-fx-font-weight: bold;");

        schoolSelector = new ComboBox<>();

        schoolSelector.setPromptText("Choose a school");
        schoolSelector.setMaxWidth(Double.MAX_VALUE);

        // Neighbourhood / address search with suggestions as you type.
        searchField = new TextField();
        searchField.setPromptText("Neighbourhood or address");
        searchSuggestions = new ContextMenu();

        Button clearSearchButton = new Button("Clear");
        clearSearchButton.setStyle("-fx-background-color: #e2e8f0;" + "-fx-text-fill: #1e293b;");

        HBox searchRow = new HBox(6, searchField, clearSearchButton);
        HBox.setHgrow(searchField, Priority.ALWAYS);

        // School type filter.
        categorySelector = new ComboBox<>();
        categorySelector.getItems().setAll(SchoolCategory.values());
        categorySelector.setValue(SchoolCategory.ALL);
        categorySelector.setMaxWidth(Double.MAX_VALUE);

        Label layersHeading = new Label("Map Layers");

        layersHeading.setStyle("-fx-font-size: 16px;" + "-fx-font-weight: bold;");

        restaurantCheck = new CheckBox("Restaurants");
        restaurantCheck.setOnAction(event -> {
            if (restaurantOverlay != null) {
                restaurantOverlay.setVisible(restaurantCheck.isSelected());
            }
        });
        restaurantCheck.setSelected(true);

        // ---------------- LEFT SIDEBAR ----------------

        Label actionsHeading = new Label("Navigation");

        actionsHeading.setStyle("-fx-font-size: 16px;" + "-fx-font-weight: bold;");

        Button findFoodButton = new Button("Find Nearby Food");
        Button returnButton = new Button("Return to School");

        walkingRouteButton = new Button("Fastest Walking Route");
        findSaferRouteButton = new Button("Find Safer Route");

        findFoodButton.setMaxWidth(Double.MAX_VALUE);
        returnButton.setMaxWidth(Double.MAX_VALUE);
        walkingRouteButton.setMaxWidth(Double.MAX_VALUE);
        findSaferRouteButton.setMaxWidth(Double.MAX_VALUE);

        walkingRouteButton.setDisable(true);
        findSaferRouteButton.setDisable(true);

// Existing styles
        findFoodButton.setStyle("-fx-background-color: #2563eb;" + "-fx-text-fill: white;" + "-fx-font-weight: bold;");

        returnButton.setStyle("-fx-background-color: #e2e8f0;" + "-fx-text-fill: #1e293b;");

// Route button styles
        walkingRouteButton.setStyle("-fx-background-color: #2563eb;" + "-fx-text-fill: white;" + "-fx-font-weight: bold;");

        findSaferRouteButton.setStyle("-fx-background-color: #16a34a;" + "-fx-text-fill: white;" + "-fx-font-weight: bold;");

        VBox leftSidebar = new VBox(
                14,
                schoolHeading,
                searchRow,
                categorySelector,
                schoolSelector,
                new Separator(),
                layersHeading,
                restaurantCheck,
                new Separator(),
                actionsHeading,
                findFoodButton,
                returnButton,
                walkingRouteButton,
                findSaferRouteButton
        );

        leftSidebar.setPadding(new Insets(20));
        leftSidebar.setPrefWidth(235);
        leftSidebar.setStyle("-fx-background-color: white;");
        root.setLeft(leftSidebar);

        // ---------------- LEFT SIDEBAR IMAGE----------------

        Image student = new Image(
                getClass().getResourceAsStream("/images/student.jpg")
        );

        ImageView studentView = new ImageView(student);

        studentView.setFitWidth(200);
        studentView.setFitHeight(270);

        studentView.setPreserveRatio(false);
        leftSidebar.getChildren().add(studentView);

        // ---------------- CENTRE MAP AREA ----------------

        Label mapTitle = new Label("Edmonton Map");

        mapTitle.setStyle("-fx-font-size: 19px;" + "-fx-font-weight: bold;");

        mapContainer = new StackPane();

        mapContainer.setStyle("-fx-background-color: #e8eef5;" + "-fx-border-color: #cbd5e1;");
        mapContainer.setPrefHeight(500);
        mapContainer.setMaxHeight(500);



        // ---------------- ARCGIS MAP ----------------

        String apiKey = System.getenv("ARCGIS_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {

            Label errorMessage = new Label("ArcGIS API key not found.\n\n" + "Check your ARCGIS_API_KEY environment variable\n" + "and restart IntelliJ.");

            errorMessage.setStyle("-fx-text-fill: #b91c1c;" + "-fx-font-size: 14px;" + "-fx-text-alignment: center;");

            mapContainer.getChildren().add(errorMessage);

            statusLabel.setText("ArcGIS API key is missing.");

        } else {
            try {
                ArcGISRuntimeEnvironment.setApiKey(apiKey);
                ArcGISMap map = new ArcGISMap(BasemapStyle.ARCGIS_STREETS);

                mapView = new MapView();
                mapView.setMap(map);

                mapView.setViewpoint(
                        new Viewpoint(
                                53.5461,
                                -113.4938,
                                50000
                        )
                );
                // Create overlay for school markers.
                schoolOverlay = new GraphicsOverlay();
                mapView.getGraphicsOverlays().add(schoolOverlay);

                mapContainer.getChildren().add(mapView);

                statusLabel.setText("Edmonton map loaded.");

                crimeOverlay = new GraphicsOverlay();
                mapView.getGraphicsOverlays().add(crimeOverlay);

                crimeHeatmapOverlay = new GraphicsOverlay();
                mapView.getGraphicsOverlays().add(crimeHeatmapOverlay);

                restaurantOverlay = new GraphicsOverlay();
                mapView.getGraphicsOverlays().add(restaurantOverlay);

                routeOverlay = new GraphicsOverlay();
                mapView.getGraphicsOverlays().add(routeOverlay);

                // Marker for a searched address, drawn above everything else.
                searchOverlay = new GraphicsOverlay();
                mapView.getGraphicsOverlays().add(searchOverlay);

                setupHeatmapSelector();

            } catch (Exception e) {throw new RuntimeException(e);}
            try {
                crimes = CrimeDataLoader.loadCrimes();

                CrimeHeatmapBuilder.addCrimeHeatmap(crimeHeatmapOverlay, crimes);

                System.out.println("Crime heatmap loaded successfully.");

            } catch (Exception e) {
                Label errorMessage = new Label("Unable to initialize the ArcGIS map.\n\n" + e.getMessage());

                errorMessage.setWrapText(true);

                mapContainer.getChildren().add(errorMessage);

                statusLabel.setText("Error initializing ArcGIS.");

                e.printStackTrace();}
            try {
                // Load and display restaurant markers
                restaurants = RestaurantDataLoader.loadRestaurants();

                RestaurantMapBuilder.addRestaurantMarkers(restaurantOverlay, restaurants);
                System.out.println("Restaurant markers loaded: " + restaurants.size());
            } catch (Exception e) {e.printStackTrace();}
        }


        // ---------------- BOTTOM STATUS ----------------

        statusLabel.setStyle("-fx-text-fill: #475569; -fx-font-size: 12px;");
        statusLabel.setMinWidth(260);

        HBox bottomBar = new HBox(15, statusLabel);
        bottomBar.setAlignment(Pos.CENTER_LEFT);
        bottomBar.setPadding(new Insets(10, 20, 10, 20));
        bottomBar.setMinHeight(48);
        bottomBar.setPrefHeight(48);
        bottomBar.setStyle("-fx-background-color: #e2e8f0;" + "-fx-border-color: #cbd5e1;");

        root.setBottom(bottomBar);

        VBox mapArea = new VBox(12, mapTitle, mapContainer, bottomBar);
        mapArea.setPadding(new Insets(20));
        VBox.setVgrow(mapContainer, Priority.ALWAYS);

        root.setCenter(mapArea);

        // ---------------- RIGHT SIDEBAR ----------------

        Label detailsHeading = new Label("School Information");

        detailsHeading.setStyle("-fx-font-size: 17px;" + "-fx-font-weight: bold;");

        selectedSchoolLabel = new Label("No school selected");
        selectedSchoolLabel.setWrapText(true);
        selectedSchoolLabel.setStyle("-fx-text-fill: #475569;");

        Label foodHeading = new Label("Nearby Food");

        foodHeading.setStyle("-fx-font-size: 16px;" + "-fx-font-weight: bold;");

        restaurantLabel = new Label("Select a school to explore nearby restaurants.");

        restaurantLabel.setWrapText(true);
        restaurantLabel.setStyle("-fx-text-fill: #475569;");

        VBox rightSidebar = new VBox(
                14,
                detailsHeading,
                selectedSchoolLabel,
                new Separator(),
                foodHeading,
                restaurantLabel
        );

        rightSidebar.setPadding(new Insets(20));
        rightSidebar.setPrefWidth(245);
        rightSidebar.setStyle("-fx-background-color: white;");

        root.setRight(rightSidebar);
        setupRestaurantClickHandler();

        // ---------------- RIGHT SIDEBAR IMAGE----------------

        Image resturant = new Image(getClass().getResourceAsStream("/images/restaurant-flat-illustration.jpg"));

        ImageView resturantView = new ImageView(resturant);

        resturantView.setFitWidth(200);
        resturantView.setFitHeight(150);

        resturantView.setPreserveRatio(false);
        rightSidebar.getChildren().add(resturantView);

        // ---------------- LOAD SCHOOL DATA ----------------

        List<School> schools = List.of();
        try {
            schools = SchoolDataLoader.loadSchools();
            schoolSelector.getItems().setAll(schools);
            if (mapView != null) {
                addSchoolMarkers(schools);
                statusLabel.setText("Loaded " + schools.size() + " schools onto the map.");
            } else {
                statusLabel.setText("Loaded " + schools.size() + " schools. Map is unavailable."
                );
            }
        } catch (IOException e) {statusLabel.setText("Unable to load school CSV data.");e.printStackTrace();}

        // ---------------- LOAD SCHOOL SPECIAL BUS DATA ----------------
        try {
            schoolSpecials = SchoolSpecialDataLoader.loadSchoolSpecials();
            System.out.println("School special routes loaded for " + schoolSpecials.size() + " schools.");
        } catch (IOException e) {
            System.out.println("Unable to load school special bus data.");
            e.printStackTrace();
        }

        // ---------------- LOAD PROPERTY DATA / NEIGHBOURHOODS ----------------
        // Start straight away with the sample file; the full dataset replaces it in the background.
        allSchools = schools;
        List<PropertyAssessment> sampleProperties = List.of();
        try {
            PropertyAssessmentDAO sampleDao = new FileCsvPaDAO(SAMPLE_PROPERTY_FILE);
            sampleProperties = sampleDao.getAllData();
            System.out.println("Sample property records loaded: " + sampleProperties.size());
        } catch (IOException e) {
            System.out.println("Unable to load sample property assessment data.");
            e.printStackTrace();
        }
        neighbourhoodDirectory = new NeighbourhoodDirectory(schools, restaurants, sampleProperties);
        loadFullPropertyData();

        // ---------------- SCHOOL SELECTION ----------------
        schoolSelector.setOnAction(event -> {
            selectedSchool = schoolSelector.getValue();
            updateRouteButtons();
            if (selectedSchool == null) {
                return;
            }
            String neighbourhood = neighbourhoodDirectory.neighbourhoodOf(selectedSchool);
            selectedSchoolLabel.setText(
                    "Name: " + selectedSchool.getName() +
                            "\n\nType: " + selectedSchool.getType() +
                            " (" + SchoolCategory.describeType(selectedSchool.getType()) + ")" +
                            "\n\nGrades: " + selectedSchool.getGrades() +
                            "\n\nAddress: " + selectedSchool.getAddress() +
                            "\n\nPostal Code: " + selectedSchool.getPostalCode() +
                            (neighbourhood == null ? "" :
                                    "\n\nNeighbourhood: " + NeighbourhoodDirectory.displayName(neighbourhood)) +
                            "\n\n" + formatSchoolSpecials(selectedSchool)
            );
            int localRestaurants = neighbourhood == null ? 0
                    : neighbourhoodDirectory.restaurantsIn(neighbourhood).size();
            restaurantLabel.setText(localRestaurants > 0
                    ? localRestaurants + (localRestaurants == 1 ? " restaurant in " : " restaurants in ")
                            + NeighbourhoodDirectory.displayName(neighbourhood)
                            + ".\n\nClick Find Nearby Food for the closest one to " + selectedSchool.getName() + "."
                    : "Click Find Nearby Food for the closest restaurant to " + selectedSchool.getName() + ".");
            // Move the map to the selected school.
            if (mapView != null) {
                mapView.setViewpoint(
                        new Viewpoint(
                                selectedSchool.getLatitude(),
                                selectedSchool.getLongitude(),
                                10000
                        )
                );
            }

            statusLabel.setText("Selected school: " + selectedSchool.getName());
        });

        // ---------------- BUTTON ACTIONS ----------------

        findFoodButton.setOnAction(event -> {
            System.out.println("Find Nearby Food button clicked!");
            findNearbyFood();
        });
        returnButton.setOnAction(event -> {

            School selectedSchool = schoolSelector.getValue();

            if (selectedSchool == null) {statusLabel.setText("Please select a school first.");

            } else {
                if (mapView != null) {
                    mapView.setViewpoint(
                            new Viewpoint(
                                    selectedSchool.getLatitude(),
                                    selectedSchool.getLongitude(),
                                    10000
                            )
                    );
                }
                statusLabel.setText("Returned to " + selectedSchool.getName());}
        });

        // ---------------- NEIGHBOURHOOD SEARCH / SCHOOL TYPE FILTER ----------------

        searchField.textProperty().addListener((observable, oldText, newText) -> {
            if (!updatingSearchText) {
                showSearchSuggestions(newText);
            }
        });
        searchField.setOnAction(event -> {
            NeighbourhoodDirectory.SearchResult result = neighbourhoodDirectory.resolve(searchField.getText());
            if (result == null) {
                searchSuggestions.hide();
                statusLabel.setText("No neighbourhood or address matches \"" + searchField.getText().trim() + "\".");
            } else {
                selectSearchResult(result);
            }
        });
        clearSearchButton.setOnAction(event -> clearSearch());
        categorySelector.setOnAction(event -> applyFilters(activeNeighbourhood != null));

        walkingRouteButton.setOnAction(event -> {findAndDisplayRoutes(false);});
        findSaferRouteButton.setOnAction(event -> {findAndDisplayRoutes(true);});



        // ---------------- DISPLAY WINDOW ----------------
        Scene scene = new Scene(root, 1250, 750);

        stage.setTitle("School Navigation App");
        stage.setMinWidth(950);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();
    }

    private void setupRestaurantClickHandler() {

        // No map (e.g. ARCGIS_API_KEY missing): the error message is already shown.
        if (mapView == null) {
            return;
        }

        mapView.setOnMouseClicked(event -> {

            if (event.getButton() != javafx.scene.input.MouseButton.PRIMARY) {
                return;
            }

            javafx.geometry.Point2D clickedPoint = new javafx.geometry.Point2D(event.getX(), event.getY());

            var identifyFuture = mapView.identifyGraphicsOverlayAsync(
                    restaurantOverlay,
                    clickedPoint,
                    15,
                    false
            );
            identifyFuture.addDoneListener(() -> {

                try {
                    var result = identifyFuture.get();
                    if (result.getGraphics().isEmpty()) {
                        return;
                    }

                    Graphic graphic = result.getGraphics().get(0);
                    String name = (String) graphic.getAttributes().get("Restaurant Name");
                    String address = (String) graphic.getAttributes().get("Address");

                    selectedRestaurant = restaurants.stream()
                            .filter(r -> r.getName().equals(name) && r.getAddress().equals(address))
                            .findFirst()
                            .orElse(null);

                    javafx.application.Platform.runLater(() -> {
                        restaurantLabel.setText("Restaurant: " + name + "\n\nAddress: " + address);
                        statusLabel.setText("Selected restaurant: " + name);
                        updateRouteButtons();
                    });
                } catch (Exception e) {e.printStackTrace();}
            });
        });
    }

    private void updateRouteButtons() {
        boolean canRoute = selectedSchool != null && selectedRestaurant != null;
        walkingRouteButton.setDisable(!canRoute);
        findSaferRouteButton.setDisable(!canRoute);
    }

    private void findAndDisplayRoutes(boolean showSaferRoute) {

        if (selectedSchool == null || selectedRestaurant == null) {
            statusLabel.setText("Please select a school and restaurant first.");
            return;
        }

        if (crimes == null || crimes.isEmpty()) {
            statusLabel.setText("Crime data is unavailable.");
            return;
        }

        walkingRouteButton.setDisable(true);
        findSaferRouteButton.setDisable(true);

        statusLabel.setText("Calculating walking routes...");

        Point start = new Point(
                selectedSchool.getLongitude(),
                selectedSchool.getLatitude(),
                SpatialReferences.getWgs84()
        );

        Point destination = new Point(
                selectedRestaurant.getLongitude(),
                selectedRestaurant.getLatitude(),
                SpatialReferences.getWgs84()
        );

        WalkingRouteService.findRoutes(
                start,
                destination,
                crimes
        ).whenComplete((result, error) -> {

            javafx.application.Platform.runLater(() -> {
                walkingRouteButton.setDisable(false);
                findSaferRouteButton.setDisable(false);

                if (error != null) {
                    statusLabel.setText("Unable to calculate walking routes.");
                    error.printStackTrace();
                    return;
                }

                routeOverlay.getGraphics().clear();

                // Draw fastest route in blue.
                Graphic fastestGraphic = new Graphic(
                        result.getFastestRoute().getGeometry(),
                        new SimpleLineSymbol(
                                SimpleLineSymbol.Style.SOLID,
                                Color.BLUE,
                                4
                        )
                );
                routeOverlay.getGraphics().add(fastestGraphic);
                if (showSaferRoute) {
                    if (result.getSaferRoute() != null) {
                        // Draw lower-risk alternative in green.
                        Graphic saferGraphic = new Graphic(
                                result.getSaferRoute().getGeometry(),
                                new SimpleLineSymbol(
                                        SimpleLineSymbol.Style.SOLID,
                                        Color.GREEN,
                                        4
                                )
                        );
                        routeOverlay.getGraphics().add(saferGraphic);
                        statusLabel.setText("Fastest route and lower-risk alternative displayed.");

                    } else {
                        statusLabel.setText("No lower-risk alternative route was found.");
                    }

                } else {
                    statusLabel.setText("Fastest walking route displayed.");
                }
                mapView.setViewpointGeometryAsync(result.getFastestRoute().getGeometry(), 100
                );
            });
        });
    }

    // ---------------- ADD SCHOOL MARKERS ----------------

    private void addSchoolMarkers(List<School> schools) {

        SimpleMarkerSymbol schoolSymbol =
                new SimpleMarkerSymbol(
                        SimpleMarkerSymbol.Style.CIRCLE,
                        Color.web("#2563EB"),
                        10
                );
        for (School school : schools) {
            Point location = new Point(
                    school.getLongitude(),
                    school.getLatitude(),
                    SpatialReferences.getWgs84()
            );
            Graphic schoolGraphic = new Graphic(location, schoolSymbol);
            schoolGraphic.getAttributes().put("School Name", school.getName());
            schoolOverlay.getGraphics().add(schoolGraphic);
        }
    }

    private void setupHeatmapSelector() {
        heatmapSelector = new ComboBox<>();

        heatmapSelector.getItems().add("Crime Heatmap");
        heatmapSelector.setPromptText("Select Heatmap");
        heatmapSelector.setValue(null);

        // Hidden when the application starts
        crimeHeatmapOverlay.setVisible(false);

        heatmapSelector.setOnAction(event -> {
            String selected = heatmapSelector.getValue();
            crimeHeatmapOverlay.setVisible("Crime Heatmap".equals(selected));
        });

        StackPane.setAlignment(heatmapSelector, Pos.TOP_RIGHT);

        StackPane.setMargin(heatmapSelector, new Insets(15));
        mapContainer.getChildren().add(heatmapSelector);
    }

    private void findNearbyFood() {

        if (selectedSchool == null) {
            statusLabel.setText("Please select a school first.");
            return;
        }
        if (restaurants == null || restaurants.isEmpty()) {
            statusLabel.setText("No restaurant data available.");
            return;
        }
        Restaurant closestRestaurant = restaurants.stream()
                .min(Comparator.comparingDouble(restaurant -> calculateDistance(
                                selectedSchool.getLatitude(),
                                selectedSchool.getLongitude(),
                                restaurant.getLatitude(),
                                restaurant.getLongitude()
                        ))).orElse(null);


        if (closestRestaurant == null) {
            statusLabel.setText("No nearby restaurant found.");
            return;
        }

        selectedRestaurant = closestRestaurant;

        // Show the restaurant marker even if the checkbox was unchecked
        restaurantCheck.setSelected(true);
        restaurantOverlay.setVisible(true);

        restaurantLabel.setText("Nearest Restaurant: " + closestRestaurant.getName() + "\n\nAddress: " + closestRestaurant.getAddress());

        statusLabel.setText("Closest restaurant found: " + closestRestaurant.getName());
        updateRouteButtons();
    }

    // ---------------- FULL PROPERTY DATA ----------------

    // Loads the full property dataset off the UI thread. The first run downloads it
    // from the Edmonton Open Data Portal (about 50 MB, roughly a minute); later runs
    // read the saved file in a second or two. Until then the sample data is used.
    private void loadFullPropertyData() {
        boolean needsDownload = !Files.exists(FULL_PROPERTY_FILE);
        if (needsDownload) {
            statusLabel.setText("Downloading Edmonton property data (about 1 minute). Sample data in use until then.");
        }

        CompletableFuture.supplyAsync(() -> {
            try {
                if (needsDownload) {
                    ApiCsvPaDAO api = new ApiCsvPaDAO();
                    System.out.println("Downloading property data via SODA" + (api.usesSoda3() ? "3" : "2") + "...");
                    api.downloadAll(FULL_PROPERTY_FILE);
                }
                PropertyAssessmentDAO dao = new FileCsvPaDAO(FULL_PROPERTY_FILE);
                return new NeighbourhoodDirectory(allSchools, restaurants, dao.getAllData());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Property data download interrupted.", e);
            }
        }).whenComplete((directory, error) -> javafx.application.Platform.runLater(() -> {
            if (error != null) {
                error.printStackTrace();
                statusLabel.setText(needsDownload
                        ? "Could not download full property data (offline?). Using sample data."
                        : "Could not read saved property data. Using sample data.");
                return;
            }

            neighbourhoodDirectory = directory;
            System.out.println("Full property data loaded: " + directory.getPropertyCount() + " properties.");

            // Refresh anything on screen that was based on the sample data.
            if (activeNeighbourhood != null) {
                showRestaurantsFor(activeNeighbourhood);
                applyFilters(false);
            } else {
                statusLabel.setText("Property data ready: " + directory.getAddressCount()
                        + " Edmonton addresses searchable.");
            }
        }));
    }

    // ---------------- NEIGHBOURHOOD SEARCH ----------------

    private static final int MAX_SUGGESTIONS = 8;
    private static final int MAX_SCHOOLS_LISTED = 8;
    private static final int MAX_RESTAURANTS_LISTED = 5;
    private static final int NEARBY_ALTERNATIVES = 3;

    private void showSearchSuggestions(String text) {
        searchSuggestions.getItems().clear();
        if (text == null || text.isBlank()) {
            searchSuggestions.hide();
            return;
        }
        for (NeighbourhoodDirectory.SearchResult result : neighbourhoodDirectory.search(text, MAX_SUGGESTIONS)) {
            MenuItem item = new MenuItem(result.label());
            item.setOnAction(event -> selectSearchResult(result));
            searchSuggestions.getItems().add(item);
        }
        if (searchSuggestions.getItems().isEmpty()) {
            searchSuggestions.hide();
        } else if (!searchSuggestions.isShowing()) {
            searchSuggestions.show(searchField, Side.BOTTOM, 0, 0);
        }
    }

    // An address resolves to its neighbourhood; then the whole neighbourhood is shown.
    private void selectSearchResult(NeighbourhoodDirectory.SearchResult result) {
        searchSuggestions.hide();
        activeNeighbourhood = result.neighbourhood();
        searchedProperty = result.property();

        updatingSearchText = true;
        searchField.setText(result.isAddress()
                ? result.property().getAddress()
                : NeighbourhoodDirectory.displayName(result.neighbourhood()));
        searchField.positionCaret(searchField.getText().length());
        updatingSearchText = false;

        showSearchedPropertyMarker();
        showRestaurantsFor(activeNeighbourhood);
        applyFilters(true);
    }

    private void clearSearch() {
        searchSuggestions.hide();
        activeNeighbourhood = null;
        searchedProperty = null;

        updatingSearchText = true;
        searchField.clear();
        updatingSearchText = false;

        showSearchedPropertyMarker();
        showRestaurantsFor(null);
        applyFilters(false);

        selectedSchoolLabel.setText("No school selected");
        restaurantLabel.setText("Select a school to explore nearby restaurants.");
    }

    // Shows the schools that match the search and type filter on the map and in the school list.
    private void applyFilters(boolean zoomToResults) {
        SchoolCategory category = categorySelector.getValue() == null
                ? SchoolCategory.ALL : categorySelector.getValue();

        List<School> matches = neighbourhoodDirectory.schoolsIn(activeNeighbourhood, category);
        List<School> shown = matches;

        // No matching school in the neighbourhood: offer the closest ones instead.
        double[] reference = referencePoint();
        if (activeNeighbourhood != null && matches.isEmpty() && reference != null) {
            shown = neighbourhoodDirectory.nearestSchools(reference[0], reference[1], category, NEARBY_ALTERNATIVES);
        }

        schoolSelector.getItems().setAll(shown);
        if (mapView != null) {
            schoolOverlay.getGraphics().clear();
            addSchoolMarkers(shown);
        }

        String typeText = category.getPluralName();

        if (activeNeighbourhood == null) {
            statusLabel.setText("Showing " + category.countText(shown.size()) + " across Edmonton.");
            return;
        }

        String place = NeighbourhoodDirectory.displayName(activeNeighbourhood);
        List<Restaurant> localRestaurants = neighbourhoodDirectory.restaurantsIn(activeNeighbourhood);

        selectedSchoolLabel.setText(buildNeighbourhoodSummary(place, category, matches, shown, reference));
        restaurantLabel.setText(buildRestaurantSummary(place, localRestaurants, reference));

        statusLabel.setText(matches.isEmpty()
                ? "No " + typeText + " in " + place + ". Showing the " + shown.size() + " closest."
                : place + ": " + category.countText(matches.size()) + ", "
                        + localRestaurants.size() + (localRestaurants.size() == 1 ? " restaurant." : " restaurants."));

        if (zoomToResults) {
            List<Point> points = new ArrayList<>();
            for (School school : shown) {
                points.add(wgs84Point(school.getLatitude(), school.getLongitude()));
            }
            for (Restaurant restaurant : localRestaurants) {
                points.add(wgs84Point(restaurant.getLatitude(), restaurant.getLongitude()));
            }
            if (reference != null) {
                points.add(wgs84Point(reference[0], reference[1]));
            }
            zoomTo(points);
        }
    }

    // The searched address if there is one, otherwise the neighbourhood centre.
    private double[] referencePoint() {
        if (searchedProperty != null) {
            return new double[]{searchedProperty.getLatitude(), searchedProperty.getLongitude()};
        }
        return activeNeighbourhood == null ? null : neighbourhoodDirectory.centreOf(activeNeighbourhood);
    }

    private String buildNeighbourhoodSummary(String place, SchoolCategory category, List<School> matches,
                                             List<School> shown, double[] reference) {
        StringBuilder text = new StringBuilder("Neighbourhood: ").append(place);
        if (searchedProperty != null) {
            text.append("\nAddress: ").append(searchedProperty.getAddress());
        }
        String distanceFrom = searchedProperty != null ? "from address" : "from neighbourhood centre";

        if (matches.isEmpty()) {
            text.append("\n\nNo ").append(category.getPluralName()).append(" in ").append(place).append(".");
            if (!shown.isEmpty()) {
                text.append("\nClosest options (").append(distanceFrom).append("):");
                appendSchoolLines(text, shown, reference, true);
            }
        } else {
            text.append("\n\n").append(category.countText(matches.size())).append(" here");
            text.append(searchedProperty != null ? " (distance " + distanceFrom + "):" : ":");
            appendSchoolLines(text, matches, reference, searchedProperty != null);
        }

        boolean anyBus = shown.stream().anyMatch(school -> schoolSpecials.containsKey(school.getName()));
        if (anyBus) {
            text.append("\n\n[ETS bus] = served by an ETS school special route.");
        }
        text.append("\n\nSelect a school for details.");
        return text.toString();
    }

    private void appendSchoolLines(StringBuilder text, List<School> schools, double[] reference, boolean withDistance) {
        int listed = Math.min(MAX_SCHOOLS_LISTED, schools.size());
        for (int i = 0; i < listed; i++) {
            School school = schools.get(i);
            text.append("\n• ").append(school.getName())
                    .append(" (").append(school.getGrades()).append(")");
            if (withDistance && reference != null) {
                text.append(", ").append(NeighbourhoodDirectory.formatDistance(NeighbourhoodDirectory.distanceMeters(
                        reference[0], reference[1], school.getLatitude(), school.getLongitude())));
            }
            if (schoolSpecials.containsKey(school.getName())) {
                text.append(" [ETS bus]");
            }
        }
        if (schools.size() > listed) {
            text.append("\n+ ").append(schools.size() - listed).append(" more in the school list");
        }
    }

    private String buildRestaurantSummary(String place, List<Restaurant> localRestaurants, double[] reference) {
        if (localRestaurants.isEmpty()) {
            return "No restaurants listed in " + place
                    + ".\n\nSelect a school and click Find Nearby Food to find the closest one.";
        }

        List<Restaurant> sorted = new ArrayList<>(localRestaurants);
        if (reference != null) {
            sorted.sort(Comparator.comparingDouble(restaurant -> NeighbourhoodDirectory.distanceMeters(
                    reference[0], reference[1], restaurant.getLatitude(), restaurant.getLongitude())));
        }

        StringBuilder text = new StringBuilder()
                .append(localRestaurants.size())
                .append(localRestaurants.size() == 1 ? " restaurant in " : " restaurants in ")
                .append(place).append(":");
        int listed = Math.min(MAX_RESTAURANTS_LISTED, sorted.size());
        for (int i = 0; i < listed; i++) {
            text.append("\n• ").append(sorted.get(i).getName());
        }
        if (sorted.size() > listed) {
            text.append("\n+ ").append(sorted.size() - listed).append(" more on the map");
        }
        return text.toString();
    }

    // Restaurants in the neighbourhood only, or all restaurants when no search is active.
    private void showRestaurantsFor(String neighbourhood) {
        if (mapView == null) {
            return;
        }
        restaurantOverlay.getGraphics().clear();
        RestaurantMapBuilder.addRestaurantMarkers(restaurantOverlay,
                neighbourhood == null ? restaurants : neighbourhoodDirectory.restaurantsIn(neighbourhood));
    }

    private void showSearchedPropertyMarker() {
        if (mapView == null) {
            return;
        }
        searchOverlay.getGraphics().clear();
        if (searchedProperty == null) {
            return;
        }
        SimpleMarkerSymbol homeSymbol = new SimpleMarkerSymbol(
                SimpleMarkerSymbol.Style.DIAMOND, Color.web("#F97316"), 16);
        homeSymbol.setOutline(new SimpleLineSymbol(SimpleLineSymbol.Style.SOLID, Color.WHITE, 2));
        Graphic home = new Graphic(
                wgs84Point(searchedProperty.getLatitude(), searchedProperty.getLongitude()), homeSymbol);
        home.getAttributes().put("Address", searchedProperty.getAddress());
        searchOverlay.getGraphics().add(home);
    }

    private void zoomTo(List<Point> points) {
        if (mapView == null || points.isEmpty()) {
            return;
        }
        PointCollection collection = new PointCollection(SpatialReferences.getWgs84());
        collection.addAll(points);
        var extent = new Multipoint(collection).getExtent();

        // All points in (almost) one spot: a fixed street-level view instead of zooming to the maximum.
        if (extent.getWidth() < 0.003 && extent.getHeight() < 0.003) {
            mapView.setViewpoint(new Viewpoint(extent.getCenter().getY(), extent.getCenter().getX(), 10000));
            return;
        }
        mapView.setViewpointGeometryAsync(extent, 60);
    }

    private static Point wgs84Point(double latitude, double longitude) {
        return new Point(longitude, latitude, SpatialReferences.getWgs84());
    }

    // Max routes listed, so a long list does not push the sidebar image off screen.
    private static final int MAX_SPECIALS_SHOWN = 6;

    private String formatSchoolSpecials(School school) {
        List<SchoolSpecial> specials = schoolSpecials.get(school.getName());

        if (specials == null || specials.isEmpty()) {
            return "School Special Buses: None found";
        }

        // Merge both directions of a route at the same stop into one entry:
        // "Route 652 to Strathcona Hs / Southgate". Keeps closest-stop order.
        Map<String, List<SchoolSpecial>> byRouteAndStop = new java.util.LinkedHashMap<>();
        for (SchoolSpecial special : specials) {
            String key = special.getRoute() + "|" + special.getStop();
            byRouteAndStop.computeIfAbsent(key, k -> new ArrayList<>()).add(special);
        }

        StringBuilder text = new StringBuilder("School Special Buses:");
        int shown = 0;

        for (List<SchoolSpecial> group : byRouteAndStop.values()) {
            if (shown == MAX_SPECIALS_SHOWN) {
                break;
            }
            SchoolSpecial first = group.get(0);
            String destinations = group.stream()
                    .map(this::stripRouteNumber)
                    .distinct()
                    .collect(java.util.stream.Collectors.joining(" / "));

            text.append("\n• Route ").append(first.getRoute())
                    .append(" to ").append(destinations)
                    .append("\n   Stop: ").append(first.getStop())
                    .append(" (").append(first.getMetres()).append(" m)");
            // Matched only because the route starts or ends near the school,
            // not because the route is named for it.
            if (group.stream().noneMatch(special -> "route title".equalsIgnoreCase(special.getBasis()))) {
                text.append("\n   (route starts/ends nearby)");
            }
            shown++;
        }

        if (byRouteAndStop.size() > shown) {
            text.append("\n+ ").append(byRouteAndStop.size() - shown).append(" more");
        }
        return text.toString();
    }

    // Headsigns repeat the route number ("671 Jasper Place Hs"), so drop it.
    private String stripRouteNumber(SchoolSpecial special) {
        String headsign = special.getHeadsign();
        String prefix = special.getRoute() + " ";
        return headsign.startsWith(prefix) ? headsign.substring(prefix.length()) : headsign;
    }

    private double calculateDistance(
            double lat1, double lon1,
            double lat2, double lon2) {

        final double EARTH_RADIUS = 6371000;

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);

        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2)
                * Math.sin(lonDistance / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS * c;
    }
}