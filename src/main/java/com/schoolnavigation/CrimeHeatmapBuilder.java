
package com.schoolnavigation;

import com.esri.arcgisruntime.geometry.Point;
import com.esri.arcgisruntime.geometry.Polygon;
import com.esri.arcgisruntime.geometry.PolygonBuilder;
import com.esri.arcgisruntime.geometry.SpatialReferences;
import com.esri.arcgisruntime.mapping.view.Graphic;
import com.esri.arcgisruntime.mapping.view.GraphicsOverlay;
import com.esri.arcgisruntime.symbology.SimpleFillSymbol;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.scene.paint.Color;

// Builds a map overlay that visualizes crime density by grouping incidents into 90m cells and drawing cell as a colored square.
public class CrimeHeatmapBuilder {

    private static final double CELL_SIZE = 90.0;

    // Holds the number of crime incidents that fall inside one grid cell.
    private static class GridCell {
        int count = 0;
    }

    // Counts crimes per 90 m grid cell, then adds one colored polygon per occupied cell to the given graphics overlay.
    public static void addCrimeHeatmap(
            GraphicsOverlay overlay,
            List<Crime> crimes) {
        Map<String, GridCell> grid = new HashMap<>();

        // Group crime incidents into 90-metre cells.
        for (Crime crime : crimes) {
            int gridX = (int) Math.floor(crime.getX() / CELL_SIZE);
            int gridY = (int) Math.floor(crime.getY() / CELL_SIZE);

            String key = gridX + "_" + gridY;

            grid.putIfAbsent(key, new GridCell());
            grid.get(key).count++;
        }

        // Create a map polygon for each occupied cell.
        for (Map.Entry<String, GridCell> entry : grid.entrySet()) {

            String[] coordinates = entry.getKey().split("_");
            int gridX = Integer.parseInt(coordinates[0]);
            int gridY = Integer.parseInt(coordinates[1]);
            int count = entry.getValue().count;
            double minX = gridX * CELL_SIZE;
            double minY = gridY * CELL_SIZE;
            double maxX = minX + CELL_SIZE;
            double maxY = minY + CELL_SIZE;

            PolygonBuilder polygonBuilder =
                    new PolygonBuilder(SpatialReferences.getWebMercator()
                    );
            polygonBuilder.addPoint(
                    new Point(minX, minY, SpatialReferences.getWebMercator())
            );
            polygonBuilder.addPoint(
                    new Point(maxX, minY, SpatialReferences.getWebMercator())
            );
            polygonBuilder.addPoint(
                    new Point(maxX, maxY, SpatialReferences.getWebMercator())
            );
            polygonBuilder.addPoint(
                    new Point(minX, maxY, SpatialReferences.getWebMercator())
            );
            Polygon polygon = polygonBuilder.toGeometry();
            SimpleFillSymbol fillSymbol =
                    new SimpleFillSymbol(
                            SimpleFillSymbol.Style.SOLID,
                            getHeatmapColor(count),
                            null
                    );
            Graphic graphic = new Graphic(polygon, fillSymbol);
            graphic.getAttributes().put("Incident Count", count);
            overlay.getGraphics().add(graphic);
        }

        System.out.println("Crime heatmap cells created: " + grid.size()
        );
    }

    // Returns a semi-transparent fill color for a cell based on its incident count: yellow (1-2), orange (3-5), deep orange (6-10), red (11+).
    private static Color getHeatmapColor(int count) {

        if (count <= 2) {return Color.web("#FFFF00", 0x66 / 255.0); // Yellow
        }

        if (count <= 5) {return Color.web("#FF9800", 0x99 / 255.0); // Orange
        }

        if (count <= 10) {return Color.web("#FF5722", 0xBB / 255.0); // Deep orange
        }
        return Color.web("#FF0000", 0xDD / 255.0); // Red
    }
}
