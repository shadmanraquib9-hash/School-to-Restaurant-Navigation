package com.schoolnavigation;

import com.esri.arcgisruntime.geometry.*;
import com.esri.arcgisruntime.tasks.networkanalysis.*;
import com.esri.arcgisruntime.loadable.LoadStatus;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class WalkingRouteService {

    private static final String ROUTE_URL = "https://route-api.arcgis.com/arcgis/rest/services/World/Route/NAServer/Route_World";

    private static final SpatialReference WEB_MERCATOR = SpatialReferences.getWebMercator();

    private static final RouteTask routeTask = new RouteTask(ROUTE_URL);

    private static final double ALTERNATIVE_OFFSET = 350.0;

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

        public double getDistanceMeters() {
            return distanceMeters;
        }

        public List<DirectionManeuver> getDirections() {
            return directions;
        }
    }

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
