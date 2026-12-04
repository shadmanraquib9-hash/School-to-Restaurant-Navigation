
package com.schoolnavigation;

import com.esri.arcgisruntime.geometry.Point;
import com.esri.arcgisruntime.geometry.Polygon;
import com.esri.arcgisruntime.geometry.PolygonBuilder;
import com.esri.arcgisruntime.geometry.SpatialReferences;
import com.esri.arcgisruntime.mapping.view.Graphic;
import com.esri.arcgisruntime.mapping.view.GraphicsOverlay;
import com.esri.arcgisruntime.symbology.SimpleFillSymbol;
import javafx.scene.paint.Color;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VehicleCrashHeatmapBuilder {

    private static final double CELL_SIZE = 115.0;

    private static class GridCell {
        int collisionTotal = 0;
    }

    public static void addCollisionHeatmap(
            GraphicsOverlay overlay,
            List<VehicleCrash> crashes) {

        Map<String, GridCell> grid = new HashMap<>();

        // Group intersections and add their collision counts.
        for (VehicleCrash crash : crashes) {

            // Ignore records without valid coordinates.
            if (crash.getX() == 0 && crash.getY() == 0) {
                continue;
            }

            int gridX = (int) Math.floor(
                    crash.getX() / CELL_SIZE
            );

            int gridY = (int) Math.floor(
                    crash.getY() / CELL_SIZE
            );

            String key = gridX + "_" + gridY;

            grid.putIfAbsent(key, new GridCell());

            grid.get(key).collisionTotal +=
                    crash.getCollisionCount();
        }

        // Create coloured cells on the map.
        for (Map.Entry<String, GridCell> entry : grid.entrySet()) {

            String[] coordinates = entry.getKey().split("_");

            int gridX = Integer.parseInt(coordinates[0]);
            int gridY = Integer.parseInt(coordinates[1]);

            int collisionTotal =
                    entry.getValue().collisionTotal;

            double minX = gridX * CELL_SIZE;
            double minY = gridY * CELL_SIZE;
            double maxX = minX + CELL_SIZE;
            double maxY = minY + CELL_SIZE;

            PolygonBuilder polygonBuilder =
                    new PolygonBuilder(
                            SpatialReferences.getWebMercator()
                    );

            polygonBuilder.addPoint(
                    new Point(minX, minY,
                            SpatialReferences.getWebMercator())
            );

            polygonBuilder.addPoint(
                    new Point(maxX, minY,
                            SpatialReferences.getWebMercator())
            );

            polygonBuilder.addPoint(
                    new Point(maxX, maxY,
                            SpatialReferences.getWebMercator())
            );

            polygonBuilder.addPoint(
                    new Point(minX, maxY,
                            SpatialReferences.getWebMercator())
            );

            Polygon polygon = polygonBuilder.toGeometry();

            SimpleFillSymbol fillSymbol =
                    new SimpleFillSymbol(
                            SimpleFillSymbol.Style.SOLID,
                            getCollisionColor(collisionTotal),
                            null
                    );

            Graphic graphic = new Graphic(polygon, fillSymbol);

            graphic.getAttributes().put(
                    "Collision Count",
                    collisionTotal
            );

            overlay.getGraphics().add(graphic);
        }

        System.out.println(
                "Collision heatmap cells created: " + grid.size()
        );
    }

    private static Color getCollisionColor(int collisionTotal) {
        if (collisionTotal <= 2) {
            return Color.web("#FFFF00", 0x66 / 255.0);
        }
        if (collisionTotal <= 5) {
            return Color.web("#FF9800", 0x99 / 255.0);
        }
        if (collisionTotal <= 10) {
            return Color.web("#FF5722", 0xBB / 255.0);
        }
        return Color.web("#FF0000", 0xDD / 255.0);
    }
}
