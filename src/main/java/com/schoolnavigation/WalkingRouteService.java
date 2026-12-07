package com.schoolnavigation;

import com.esri.arcgisruntime.geometry.*;
import com.esri.arcgisruntime.tasks.networkanalysis.*;
import com.esri.arcgisruntime.loadable.LoadStatus;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class WalkingRouteService {

    // URL of Esri's World Route service, for calculating walking routes.
    private static final String ROUTE_URL = "https://route-api.arcgis.com/arcgis/rest/services/World/Route/NAServer/Route_World";

    // Web Mercator spatial reference used so all route geometry and grid math share one coordinate system.
    private static final SpatialReference WEB_MERCATOR = SpatialReferences.getWebMercator();

    // Shared Esri RouteTask that sends route requests to ROUTE_URL.
    private static final RouteTask routeTask = new RouteTask(ROUTE_URL);

    private static final double ALTERNATIVE_OFFSET = 350.0;

    // Holds the result of one calculated route: geometry, crime risk score, distance, and turn-by-turn directions.
    public static class SafeRouteResult {
        private final Polyline geometry;
        private final double riskScore;
        private final double distanceMeters;
        private final List<DirectionManeuver> directions;

        public SafeRouteResult(
                Polyline geometry,
                double riskScore,
                double distanceMeters,
                List<DirectionManeuver> directions) {

            this.geometry = geometry;
            this.riskScore = riskScore;
            this.distanceMeters = distanceMeters;
            this.directions = directions;
        }

        public Polyline getGeometry() {
            return geometry;
        }

        public double getRiskScore() {
            return riskScore;
        }
    }

    // Pairs the fastest route with the safer alternative so the two can be compared; saferRoute may be null if no safer option was found.
    public static class RouteComparisonResult {

        private final SafeRouteResult fastestRoute;
        private final SafeRouteResult saferRoute;

        public RouteComparisonResult(SafeRouteResult fastestRoute, SafeRouteResult saferRoute) {
            this.fastestRoute = fastestRoute;
            this.saferRoute = saferRoute;
        }

        public SafeRouteResult getFastestRoute() {
            return fastestRoute;
        }

        public SafeRouteResult getSaferRoute() {
            return saferRoute;
        }
    }

    // Calculates the fastest walking route and, one with lower crime risk for safer alternative; returns both as a RouteComparisonResult. (saferRoute will be null when no safer option is found)
    public static CompletableFuture<RouteComparisonResult> findRoutes(
            Point start,
            Point destination,
            List<Crime> crimes) {

        return CompletableFuture.supplyAsync(() -> {

            try {
                ensureRouteTaskLoaded();

                Map<String, Integer> riskGrid = CrimeRiskCalculator.calculateRisk(crimes);

                List<TravelMode> travelModes = routeTask.getRouteTaskInfo().getTravelModes();

                TravelMode walkingMode = travelModes.stream()
                        .filter(mode -> mode.getName().toLowerCase().contains("walk"))
                        .findFirst().orElseThrow(() -> new IllegalStateException("Walking travel mode was not found."));

                Point startPoint = (Point) GeometryEngine.project(start, WEB_MERCATOR);

                Point endPoint = (Point) GeometryEngine.project(destination, WEB_MERCATOR);

                // Calculate the fastest walking route.
                SafeRouteResult fastestRoute = calculateRoute(
                        startPoint,
                        endPoint,
                        walkingMode,
                        riskGrid
                );

                if (fastestRoute == null) {throw new IllegalStateException("Unable to calculate the fastest walking route.");}

                // Generate one alternative waypoint.
                Point waypoint = createAlternativeWaypoint(startPoint, endPoint);
                SafeRouteResult saferRoute = null;

                if (waypoint != null) {

                    try {
                        SafeRouteResult alternativeRoute = calculateRoute(
                                startPoint,
                                waypoint,
                                endPoint,
                                walkingMode,
                                riskGrid
                        );
                        // Only keep the alternative if its risk is lower.
                        if (alternativeRoute != null && alternativeRoute.getRiskScore() < fastestRoute.getRiskScore()) {
                            saferRoute = alternativeRoute;
                        }

                    } catch (Exception e) {System.out.println("Alternative route could not be calculated.");}
                }

                return new RouteComparisonResult(fastestRoute, saferRoute);

            } catch (Exception e) {throw new RuntimeException("Unable to calculate walking routes.", e);}
        });
    }

    // Ensures the Esri RouteTask is loaded. Blocks the calling thread until loading finishes and throwing if the route service fails to load.
    private static void ensureRouteTaskLoaded() throws Exception {

        if (routeTask.getLoadStatus() == LoadStatus.LOADED) {
            return;
        }

        java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);

        routeTask.addDoneLoadingListener(latch::countDown);
        routeTask.loadAsync();
        latch.await();

        if (routeTask.getLoadStatus() != LoadStatus.LOADED) {
            throw new IllegalStateException("Route service failed to load.", routeTask.getLoadError());
        }
    }

    // Convenience overload that calculates a direct walking route from start to destination (no waypoint) by delegating to the full calculateRoute method.
    private static SafeRouteResult calculateRoute(
            Point start,
            Point destination,
            TravelMode walkingMode,
            Map<String, Integer> riskGrid) throws Exception {

        return calculateRoute(
                start,
                null,
                destination,
                walkingMode,
                riskGrid
        );
    }

    // Requests a walking route from the Esri service. Scores the crime risk and distance then returns it as SafeRouteResult, or null if no found.
    private static SafeRouteResult calculateRoute(
            Point start,
            Point waypoint,
            Point destination,
            TravelMode walkingMode,
            Map<String, Integer> riskGrid) throws Exception {

        RouteParameters parameters = routeTask.createDefaultParametersAsync().get();

        List<Stop> stops = new ArrayList<>();

        stops.add(new Stop(start));

        if (waypoint != null) {
            stops.add(new Stop(waypoint));
        }

        stops.add(new Stop(destination));

        parameters.setStops(stops);
        parameters.setTravelMode(walkingMode);
        parameters.setReturnRoutes(true);
        parameters.setReturnDirections(true);

        RouteResult result = routeTask.solveRouteAsync(parameters).get();

        if (result.getRoutes().isEmpty()) {
            return null;
        }

        Route route = result.getRoutes().get(0);

        Polyline geometry = (Polyline) GeometryEngine.project(route.getRouteGeometry(), WEB_MERCATOR);

        double riskScore = calculateRouteRisk(geometry, riskGrid);

        double distance = GeometryEngine.length(geometry);

        return new SafeRouteResult(
                geometry,
                riskScore,
                distance,
                route.getDirectionManeuvers()
        );
    }

    // Creates another waypoint by offsetting the midpoint of the start-end line by ALTERNATIVE_OFFSET meters perpendicular to it; returns null if start and end are the same point.
    private static Point createAlternativeWaypoint(Point start, Point end) {

        double dx = end.getX() - start.getX();
        double dy = end.getY() - start.getY();

        double length = Math.sqrt(dx * dx + dy * dy);

        if (length == 0) {return null;}

        double perpendicularX = -dy / length;
        double perpendicularY = dx / length;

        double midpointX = (start.getX() + end.getX()) / 2.0;
        double midpointY = (start.getY() + end.getY()) / 2.0;

        return new Point(
                midpointX + perpendicularX * ALTERNATIVE_OFFSET,
                midpointY + perpendicularY * ALTERNATIVE_OFFSET,
                WEB_MERCATOR);
    }

    // Scores a route danger by sampling points every 45 m along it, mapping each to a 90 m grid cell, and summing the risk of each distinct cell visited.
    private static double calculateRouteRisk(Polyline route, Map<String, Integer> riskGrid) {

        double length = GeometryEngine.length(route);

        double sampleInterval = 45.0;

        int samples = Math.max(1, (int) Math.ceil(length / sampleInterval));

        Set<String> visitedCells = new HashSet<>();

        double totalRisk = 0;

        for (int i = 0; i <= samples; i++) {

            double distance = Math.min(i * sampleInterval, length);

            Point point = GeometryEngine.createPointAlong(route, distance);

            int gridX = (int) Math.floor(point.getX() / 90.0);
            int gridY = (int) Math.floor(point.getY() / 90.0);
            String key = gridX + "_" + gridY;

            if (visitedCells.add(key)) {totalRisk += riskGrid.getOrDefault(key, 0);}
        }
        return totalRisk;
    }
}
