package com.thronerush.view.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.MapObjects;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.thronerush.model.Arena;
import com.thronerush.model.Box;
import com.thronerush.model.PlayerId;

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
        zones.add(rectangle(ArenaLoader.GOAL, 0f, 0f, 32f, 368f));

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

    /** Chaque zone « victoire » est rangée sous le joueur de sa propriété « joueur » ; sans propriété, ignorée. */
    @Test
    void readsTheThroneOfEachPlayer() {
        MapObjects zones = new MapObjects();
        RectangleMapObject throne1 = rectangle(ArenaLoader.GOAL, 4400f, 0f, 80f, 368f);
        throne1.getProperties().put(ArenaLoader.GOAL_PLAYER, 1);
        RectangleMapObject throne2 = rectangle(ArenaLoader.GOAL, 0f, 0f, 80f, 368f);
        throne2.getProperties().put(ArenaLoader.GOAL_PLAYER, 2);
        zones.add(throne1);
        zones.add(throne2);
        zones.add(rectangle(ArenaLoader.GOAL, 2000f, 0f, 80f, 368f));

        Arena arena = ArenaLoader.fromObjects(zones);

        assertEquals(new Box(4400f, 0f, 80f, 368f), arena.getGoals().get(PlayerId.P1));
        assertEquals(new Box(0f, 0f, 80f, 368f), arena.getGoals().get(PlayerId.P2));
        assertEquals(2, arena.getGoals().size());
        assertTrue(arena.getSolids().isEmpty());
    }
}
