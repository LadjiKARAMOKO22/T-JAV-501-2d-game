package com.thronerush.view.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.MapObjects;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.thronerush.model.Arena;
import com.thronerush.model.Box;

/** Conversion des objets Tiled en Arena, sans charger de texture ni ouvrir de fenêtre. */
class ArenaLoaderTest {

    private static RectangleMapObject rectangle(String name, float x, float y, float width, float height) {
        RectangleMapObject object = new RectangleMapObject(x, y, width, height);
        object.setName(name);
        return object;
    }

    @Test
    void readsSeveralLayers() {
        MapObjects collisions = new MapObjects();
        collisions.add(rectangle(ArenaLoader.SOLID, 0f, 0f, 912f, 48f));
        MapObjects zones = new MapObjects();
        zones.add(rectangle(ArenaLoader.DEATH, 912f, 0f, 48f, 32f));
        zones.add(rectangle("victoire", 0f, 0f, 32f, 368f));

        Arena arena = ArenaLoader.fromObjects(collisions, zones);

        assertEquals(1, arena.getSolids().size());
        assertEquals(new Box(912f, 0f, 48f, 32f), arena.getDeathZones().get(0));
    }

    @Test
    void sortsSolidsAndPlatformsAndIgnoresTheRest() {
        MapObjects objects = new MapObjects();
        objects.add(rectangle(ArenaLoader.SOLID, 960f, 0f, 2560f, 48f));
        objects.add(rectangle(ArenaLoader.PLATFORM, 1440f, 96f, 64f, 16f));
        objects.add(rectangle("mort", 912f, 0f, 48f, 32f));
        MapObject point = new MapObject();
        point.setName(ArenaLoader.SOLID);
        objects.add(point);

        Arena arena = ArenaLoader.fromObjects(objects);

        assertEquals(1, arena.getSolids().size());
        assertEquals(new Box(960f, 0f, 2560f, 48f), arena.getSolids().get(0));
        assertEquals(1, arena.getPlatforms().size());
        assertEquals(112f, arena.getPlatforms().get(0).top(), 0.0001f);
        assertEquals(1, arena.getDeathZones().size());
    }
}
