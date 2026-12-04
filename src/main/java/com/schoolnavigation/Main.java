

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
import com.esri.arcgisruntime.geometry.GeometryEngine;
import javafx.scene.paint.Color;
import java.io.IOException;
import java.util.List;

public class Main extends Application {

    private MapView mapView;
    private GraphicsOverlay schoolOverlay;
    private GraphicsOverlay crimeOverlay;
    private Label statusLabel;
    private Label selectedSchoolLabel;
    private Label restaurantLabel;
    private GraphicsOverlay crimeHeatmapOverlay;
    private GraphicsOverlay collisionHeatmapOverlay;
    private ComboBox<String> heatmapSelector;
    private StackPane mapContainer;

    @Override
    public void start(Stage stage) {

        // ---------------- MAIN LAYOUT ----------------

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #f3f6fa;");

        statusLabel = new Label("Initializing application...");

        // ---------------- TOP HEADER ----------------

        Label title = new Label("School Navigation");

        title.setStyle(
                "-fx-font-size: 23px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: white;"
        );

        Label subtitle = new Label(
                "Edmonton School, Transit and Food Finder"
        );

        subtitle.setStyle(
                "-fx-text-fill: #dbeafe;" +
                        "-fx-font-size: 12px;"
        );

        VBox headerText = new VBox(4, title, subtitle);

        HBox header = new HBox(headerText);
        header.setPadding(new Insets(18, 25, 18, 25));
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-background-color: #1e3a5f;");

        root.setTop(header);

        // ---------------- LEFT SIDEBAR ----------------

        Label schoolHeading = new Label("Select School");

        schoolHeading.setStyle(
                "-fx-font-size: 17px;" +
                        "-fx-font-weight: bold;"
        );

        ComboBox<School> schoolSelector = new ComboBox<>();

        schoolSelector.setPromptText("Choose a school");
        schoolSelector.setMaxWidth(Double.MAX_VALUE);

        Label layersHeading = new Label("Map Layers");

        layersHeading.setStyle(
                "-fx-font-size: 16px;" +
                        "-fx-font-weight: bold;"
        );

        CheckBox schoolBusCheck =
                new CheckBox("School Bus Routes (coming soon)");

        CheckBox restaurantCheck =
                new CheckBox("Restaurants");

        schoolBusCheck.setDisable(true);
        restaurantCheck.setSelected(true);

        Label actionsHeading = new Label("Navigation");

        actionsHeading.setStyle(
                "-fx-font-size: 16px;" +
                        "-fx-font-weight: bold;"
        );

        Button findFoodButton = new Button("Find Nearby Food");
        Button returnButton = new Button("Return to School");

        findFoodButton.setMaxWidth(Double.MAX_VALUE);
        returnButton.setMaxWidth(Double.MAX_VALUE);

        findFoodButton.setStyle(
                "-fx-background-color: #2563eb;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;"
        );

        returnButton.setStyle(
                "-fx-background-color: #e2e8f0;" +
                        "-fx-text-fill: #1e293b;"
        );

        VBox leftSidebar = new VBox(
                14,
                schoolHeading,
                schoolSelector,
                new Separator(),
                layersHeading,
                schoolBusCheck,
                restaurantCheck,
                new Separator(),
                actionsHeading,
                findFoodButton,
                returnButton
        );

        leftSidebar.setPadding(new Insets(20));
        leftSidebar.setPrefWidth(235);
        leftSidebar.setStyle("-fx-background-color: white;");

        root.setLeft(leftSidebar);

        // ---------------- CENTRE MAP AREA ----------------

        Label mapTitle = new Label("Edmonton Map");

        mapTitle.setStyle(
                "-fx-font-size: 19px;" +
                        "-fx-font-weight: bold;"
        );

        mapContainer = new StackPane();

        mapContainer.setStyle(
                "-fx-background-color: #e8eef5;" +
                        "-fx-border-color: #cbd5e1;"
        );

        VBox mapArea = new VBox(12, mapTitle, mapContainer);
        mapArea.setPadding(new Insets(20));

        VBox.setVgrow(mapContainer, Priority.ALWAYS);

        // ---------------- ARCGIS MAP ----------------

        String apiKey = System.getenv("ARCGIS_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {

            Label errorMessage = new Label(
                    "ArcGIS API key not found.\n\n" +
                            "Check your ARCGIS_API_KEY environment variable\n" +
                            "and restart IntelliJ."
            );

            errorMessage.setStyle(
                    "-fx-text-fill: #b91c1c;" +
                            "-fx-font-size: 14px;" +
                            "-fx-text-alignment: center;"
            );

            mapContainer.getChildren().add(errorMessage);

            statusLabel.setText("ArcGIS API key is missing.");

        } else {

            try {

                ArcGISRuntimeEnvironment.setApiKey(apiKey);

                ArcGISMap map = new ArcGISMap(
                        BasemapStyle.ARCGIS_STREETS
                );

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

                collisionHeatmapOverlay = new GraphicsOverlay();
                mapView.getGraphicsOverlays().add(collisionHeatmapOverlay);

                setupHeatmapSelector();

                //displayCrimeMarkers();

            } catch (Exception e) {
                throw new RuntimeException(e);
            } try {
                List<Crime> crimes = CrimeDataLoader.loadCrimes();

                CrimeHeatmapBuilder.addCrimeHeatmap(
                        crimeHeatmapOverlay,
                        crimes
                );

                System.out.println("Crime heatmap loaded successfully.");

            } catch (Exception e) {

                Label errorMessage = new Label(
                        "Unable to initialize the ArcGIS map.\n\n" +
                                e.getMessage()
                );

                errorMessage.setWrapText(true);

                mapContainer.getChildren().add(errorMessage);

                statusLabel.setText("Error initializing ArcGIS.");

                e.printStackTrace();
            } try {
                List<VehicleCrash> crashes =
                        VehicleCrashDataLoader.loadCrashes();

                VehicleCrashHeatmapBuilder.addCollisionHeatmap(
                        collisionHeatmapOverlay,
                        crashes
                );

                System.out.println(
                        "Collision heatmap loaded: " + crashes.size()
                );

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        root.setCenter(mapArea);

        // ---------------- RIGHT SIDEBAR ----------------

        Label detailsHeading = new Label("School Information");

        detailsHeading.setStyle(
                "-fx-font-size: 17px;" +
                        "-fx-font-weight: bold;"
        );

        selectedSchoolLabel = new Label("No school selected");
        selectedSchoolLabel.setWrapText(true);
        selectedSchoolLabel.setStyle("-fx-text-fill: #475569;");

        Label foodHeading = new Label("Nearby Food");

        foodHeading.setStyle(
                "-fx-font-size: 16px;" +
                        "-fx-font-weight: bold;"
        );

        restaurantLabel = new Label(
                "Select a school to explore nearby restaurants."
        );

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

        // ---------------- LOAD SCHOOL DATA ----------------

        List<School> schools = List.of();

        try {

            schools = SchoolDataLoader.loadSchools();

            schoolSelector.getItems().setAll(schools);

            if (mapView != null) {

                addSchoolMarkers(schools);

                statusLabel.setText(
                        "Loaded " + schools.size() +
                                " schools onto the map."
                );

            } else {

                statusLabel.setText(
                        "Loaded " + schools.size() +
                                " schools. Map is unavailable."
                );
            }

        } catch (IOException e) {

            statusLabel.setText("Unable to load school CSV data.");

            e.printStackTrace();
        }

        // ---------------- SCHOOL SELECTION ----------------

        schoolSelector.setOnAction(event -> {

            School selectedSchool = schoolSelector.getValue();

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

            restaurantLabel.setText(
                    "Restaurant information will be loaded for " +
                            selectedSchool.getName() + "."
            );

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

            statusLabel.setText(
                    "Selected school: " + selectedSchool.getName()
            );
        });

        // ---------------- BUTTON ACTIONS ----------------

        findFoodButton.setOnAction(event -> {

            if (schoolSelector.getValue() == null) {

                statusLabel.setText(
                        "Please select a school first."
                );

            } else {

                statusLabel.setText(
                        "Searching for nearby restaurants..."
                );
            }
        });

        returnButton.setOnAction(event -> {

            School selectedSchool = schoolSelector.getValue();

            if (selectedSchool == null) {

                statusLabel.setText(
                        "Please select a school first."
                );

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

                statusLabel.setText(
                        "Returned to " + selectedSchool.getName()
                );
            }
        });

        // ---------------- BOTTOM STATUS BAR ----------------

        HBox statusBar = new HBox(statusLabel);

        statusBar.setPadding(
                new Insets(10, 20, 10, 20)
        );

        statusBar.setStyle(
                "-fx-background-color: #e2e8f0;" +
                        "-fx-border-color: #cbd5e1;"
        );

        root.setBottom(statusBar);

        // ---------------- DISPLAY WINDOW ----------------

        Scene scene = new Scene(root, 1250, 750);

        stage.setTitle("School Navigation App");
        stage.setMinWidth(950);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();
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

            Graphic schoolGraphic = new Graphic(
                    location,
                    schoolSymbol
            );

            schoolGraphic.getAttributes().put(
                    "School Name",
                    school.getName()
            );

            schoolOverlay.getGraphics().add(schoolGraphic);
        }
    }

    private void displayCrimeMarkers() throws IOException {

        List<Crime> crimes = CrimeDataLoader.loadCrimes();

        SimpleMarkerSymbol crimeSymbol = new SimpleMarkerSymbol(
                SimpleMarkerSymbol.Style.CIRCLE,
                Color.web("#E53935"),
                7
        );

        for (Crime crime : crimes) {

            Point webMercatorPoint = new Point(
                    crime.getX(),
                    crime.getY(),
                    SpatialReferences.getWebMercator()
            );

            Point geographicPoint = (Point) GeometryEngine.project(
                    webMercatorPoint,
                    SpatialReferences.getWgs84()
            );

            Graphic graphic = new Graphic(
                    geographicPoint,
                    crimeSymbol
            );

            graphic.getAttributes().put("Category", crime.getCategory());
            graphic.getAttributes().put("Group", crime.getGroup());
            graphic.getAttributes().put("Type", crime.getType());
            graphic.getAttributes().put("Intersection", crime.getIntersection());
            graphic.getAttributes().put("Reported Year", crime.getReportedYear());

            crimeOverlay.getGraphics().add(graphic);
        }

        System.out.println("Crime markers loaded: " + crimes.size());
    }

    private void setupHeatmapSelector() {

        heatmapSelector = new ComboBox<>();

        heatmapSelector.getItems().addAll(
                "Crime Heatmap",
                "Vehicle Collision Heatmap"
        );

        heatmapSelector.setValue("Crime Heatmap");

        heatmapSelector.setPromptText("Select Heatmap");

        heatmapSelector.setOnAction(event -> {

            String selected = heatmapSelector.getValue();

            crimeHeatmapOverlay.setVisible(
                    "Crime Heatmap".equals(selected)
            );

            collisionHeatmapOverlay.setVisible(
                    "Vehicle Collision Heatmap".equals(selected)
            );
        });

        crimeHeatmapOverlay.setVisible(true);
        collisionHeatmapOverlay.setVisible(false);

        StackPane.setAlignment(
                heatmapSelector,
                Pos.TOP_RIGHT
        );

        StackPane.setMargin(
                heatmapSelector,
                new Insets(15)
        );

        mapContainer.getChildren().add(heatmapSelector);
    }

    // ---------------- RELEASE ARCGIS RESOURCES ----------------

    @Override
    public void stop() {

        if (mapView != null) {
            mapView.dispose();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}

