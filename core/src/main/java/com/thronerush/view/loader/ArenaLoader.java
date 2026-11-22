package com.thronerush.view.loader;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.MapObjects;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.math.Rectangle;
import com.thronerush.model.Arena;
import com.thronerush.model.Box;
import com.thronerush.model.PlayerId;

/**
 * Fabrique une {@link Arena} à partir d'une map Tiled (pattern Factory).
 * Seul maillon de la chaîne des collisions qui dépend de LibGDX.
 *
 * <p>TmxMapLoader retourne déjà l'axe Y : les rectangles lus ici sont dans le repère du jeu
 * (origine en bas à gauche). Le sol central de castle.tmx devient y = 0, hauteur 48.
 */
public final class ArenaLoader {
    /** Calque d'objets Tiled qui contient le décor physique. */
    public static final String COLLISION_LAYER = "collisions";
    /** Calque d'objets Tiled qui contient les zones de jeu (spawns, victoire, mort). */
    public static final String ZONES_LAYER = "zones";
    /** Nom d'un rectangle qui bloque de tous les côtés. */
    public static final String SOLID = "solide";
    /** Nom d'un rectangle traversable par le dessous. */
    public static final String PLATFORM = "plateforme";
    /** Nom d'un rectangle qui tue le combattant qui y entre (fond des trous). */
    public static final String DEATH = "mort";
    /** Nom de la zone de trône d'un joueur ; sa propriété {@value #GOAL_PLAYER} vaut 1 ou 2. */
    public static final String GOAL = "victoire";
    /** Propriété Tiled qui désigne le joueur d'une zone {@value #GOAL}. */
    public static final String GOAL_PLAYER = "joueur";

    /** Fabrique statique : aucune instance. */
    private ArenaLoader() {
    }

    /**
     * Construit le décor d'une map Tiled chargée.
     *
     * @param map map déjà chargée par TmxMapLoader
     * @return décor lu dans les calques {@value #COLLISION_LAYER} et {@value #ZONES_LAYER}
     * @throws IllegalArgumentException si un des deux calques est absent
     */
    public static Arena load(TiledMap map) {
        return fromObjects(layer(map, COLLISION_LAYER).getObjects(), layer(map, ZONES_LAYER).getObjects());
    }

    /**
     * Cherche un calque obligatoire.
     *
     * @param map map Tiled chargée
     * @param name nom du calque
     * @return le calque trouvé
     * @throws IllegalArgumentException si le calque est absent
     */
    private static MapLayer layer(TiledMap map, String name) {
        MapLayer layer = map.getLayers().get(name);
        if (layer == null) {
            throw new IllegalArgumentException("calque « " + name + " » introuvable dans la map");
        }
        return layer;
    }

    /**
     * Range les rectangles nommés {@value #SOLID}, {@value #PLATFORM}, {@value #DEATH} ou {@value #GOAL},
     * ignore tout le reste.
     * Testable sans fenêtre : les objets peuvent être créés à la main.
     *
     * @param layers objets d'un ou plusieurs calques
     * @return arène construite avec les rectangles reconnus
     */
    public static Arena fromObjects(MapObjects... layers) {
        List<Box> solids = new ArrayList<>();
        List<Box> platforms = new ArrayList<>();
        List<Box> deathZones = new ArrayList<>();
        Map<PlayerId, Box> goals = new EnumMap<>(PlayerId.class);
        for (MapObjects objects : layers) {
            for (MapObject object : objects) {
                if (!(object instanceof RectangleMapObject rectangleObject)) {
                    continue;
                }
                Rectangle r = rectangleObject.getRectangle();
                Box box = new Box(r.x, r.y, r.width, r.height);
                if (SOLID.equals(object.getName())) {
                    solids.add(box);
                } else if (PLATFORM.equals(object.getName())) {
                    platforms.add(box);
                } else if (DEATH.equals(object.getName())) {
                    deathZones.add(box);
                } else if (GOAL.equals(object.getName())) {
                    Integer number = object.getProperties().get(GOAL_PLAYER, Integer.class);
                    for (PlayerId player : PlayerId.values()) {
                        if (number != null && number == player.getNumber()) goals.put(player, box);
                    }
                }
            }
        }
        return new Arena(solids, platforms, deathZones, goals);
    }
}
