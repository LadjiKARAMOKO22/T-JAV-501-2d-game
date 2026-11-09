package com.thronerush.view.loader;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.math.Rectangle;
import com.thronerush.model.Box;
import com.thronerush.model.Terrain;

/**
 * Lit la géométrie d'une map Tiled pour la physique : chaque rectangle du calque d'objets
 * « collisions » est un bloc solide (sol, fond de fosse, marche, plateforme, mur).
 * TmxMapLoader a déjà converti les y de Tiled (vers le bas) en y LibGDX (vers le haut).
 */
public final class TerrainLoader {
    private TerrainLoader() {
    }

    public static Terrain load(TiledMap map) {
        return new Terrain(rectangles(map.getLayers().get("collisions")));
    }

    private static List<Box> rectangles(MapLayer layer) {
        List<Box> boxes = new ArrayList<>();
        if (layer == null) {
            return boxes;
        }
        for (MapObject object : layer.getObjects()) {
            if (object instanceof RectangleMapObject) {
                Rectangle r = ((RectangleMapObject) object).getRectangle();
                boxes.add(new Box(r.x, r.y, r.width, r.height));
            }
        }
        return boxes;
    }
}
