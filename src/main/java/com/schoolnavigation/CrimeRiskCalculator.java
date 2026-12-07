package com.schoolnavigation;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CrimeRiskCalculator {

    // Must match CrimeHeatmapBuilder.
    private static final double CELL_SIZE = 90.0;

    // Project-defined risk weights, not official crime severity ratings.
    private static final Map<String, Integer> RISK_WEIGHTS = Map.of(
            "Disorder", 2,
            "Drugs", 3,
            "Non-Violent", 1,
            "Other", 1,
            "Traffic", 1,
            "Violent Weapons", 5
    );

    // Builds a risk grid by assigning each crime to a 90m cell and summing crime-category weights (default weight 1) per cell; returns a map of cell key ("x_y") to total risk.
    public static Map<String, Integer> calculateRisk(
            List<Crime> crimes) {

        Map<String, Integer> riskGrid = new HashMap<>();

        for (Crime crime : crimes) {

            int gridX = (int) Math.floor(crime.getX() / CELL_SIZE);
            int gridY = (int) Math.floor(crime.getY() / CELL_SIZE);

            String key = gridX + "_" + gridY;
            String category = crime.getCategory().trim();
            int weight = RISK_WEIGHTS.getOrDefault(category, 1);
            riskGrid.merge(key, weight, Integer::sum);
        }
        return riskGrid;
    }
}
