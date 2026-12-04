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
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.control.TextField;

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

        ComboBox<School> schoolSelector = new ComboBox<>();

        schoolSelector.setPromptText("Choose a school");
        schoolSelector.setMaxWidth(Double.MAX_VALUE);

        Label layersHeading = new Label("Map Layers");

        layersHeading.setStyle("-fx-font-size: 16px;" + "-fx-font-weight: bold;");

        restaurantCheck = new CheckBox("Restaurants");
        restaurantCheck.setOnAction(event -> {
            restaurantOverlay.setVisible(restaurantCheck.isSelected());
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
        // ---------------- SCHOOL SELECTION ----------------
        schoolSelector.setOnAction(event -> {
            selectedSchool = schoolSelector.getValue();
            updateRouteButtons();
            if (selectedSchool == null) {
                return;
            }
            selectedSchoolLabel.setText(
                    "Name: " + selectedSchool.getName() +
                            "\n\nType: " + selectedSchool.getType() +
                            "\n\nGrades: " + selectedSchool.getGrades() +
                            "\n\nAddress: " + selectedSchool.getAddress() +
                            "\n\nPostal Code: " + selectedSchool.getPostalCode()
            );
            restaurantLabel.setText("Restaurant information will be loaded for " + selectedSchool.getName() + ".");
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