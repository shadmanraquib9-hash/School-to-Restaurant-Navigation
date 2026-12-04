
package com.schoolnavigation;

import com.esri.arcgisruntime.geometry.Point;
import com.esri.arcgisruntime.geometry.SpatialReferences;
import com.esri.arcgisruntime.mapping.view.Graphic;
import com.esri.arcgisruntime.mapping.view.GraphicsOverlay;
import com.esri.arcgisruntime.symbology.SimpleMarkerSymbol;
import javafx.scene.paint.Color;
import java.util.List;

public class RestaurantMapBuilder {
    public static void addRestaurantMarkers(GraphicsOverlay overlay, List<Restaurant> restaurants) {
        SimpleMarkerSymbol restaurantSymbol =
                new SimpleMarkerSymbol(
                        SimpleMarkerSymbol.Style.CIRCLE,
                        Color.GREEN,
                        9
                );
        for (Restaurant restaurant : restaurants) {

            Point location = new Point(restaurant.getLongitude(), restaurant.getLatitude(), SpatialReferences.getWgs84());

            Graphic graphic = new Graphic(location, restaurantSymbol);

            graphic.getAttributes().put("Restaurant Name", restaurant.getName());

            graphic.getAttributes().put("Address", restaurant.getAddress());
            overlay.getGraphics().add(graphic);
        }
    }
}
