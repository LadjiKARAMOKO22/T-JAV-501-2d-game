package com.thronerush.view.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTile;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TiledMapTileSet;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.thronerush.config.MapChoice;
import com.thronerush.model.Box;
import com.thronerush.model.PlayerId;
import com.thronerush.view.ui.Palette;

/**
 * Effets de lumière posés sur le décor, sans toucher aux tuiles ni à la physique :
 * <ul>
 *   <li>halo vacillant autour de chaque torche, lanterne et cristal animé de la map ;</li>
 *   <li>rayons de lumière obliques venus d'en haut ;</li>
 *   <li>portail lumineux sur chaque zone « victoire », aux couleurs du joueur qui doit l'atteindre ;</li>
 *   <li>brume au ras du sol, éclairs (donjon) et vignettage façon cinéma.</li>
 * </ul>
 * Tout est dessiné au ShapeRenderer du jeu, en coordonnées monde.
 */
public class DecorEffects {
    /** Nature d'une source de lumière trouvée dans la map. */
    private enum LightKind { TORCH, LANTERN, CRYSTAL }

    private record Light(float x, float y, LightKind kind, float phase) {
    }

    /** Réglages propres à chaque map. */
    private record Style(Color glow, Color shaft, Color fog, float fogDensity, float shaftAlpha,
                         float shaftSlant, boolean lightning) {
    }

    private static final int PORTAL_SPARKS = 48;

    private final Style style;
    private final List<Light> lights = new ArrayList<>();
    private final float mapWidth;
    private final float mapHeight;

    /** Zones d'arrivée et la couleur de leur propriétaire. */
    private final Rectangle[] portals;
    private final Color[] portalColors;
    private final float[][] sparkX;
    private final float[][] sparkY;
    private final float[][] sparkSpeed;

    /** Couleurs temporaires réutilisées pour les dégradés : aucune allocation par image. */
    private final Color scratchA = new Color();
    private final Color scratchB = new Color();
    private float time;
    private float lightningTimer = MathUtils.random(4f, 8f);
    /** Intensité actuelle du flash d'éclair, de 0 à 1. */
    private float lightning;
    /** Second coup de l'éclair, juste après le premier. */
    private float lightningEcho = -1f;

    public DecorEffects(TiledMap map, MapChoice choice, Map<PlayerId, Box> goals) {
        this.style = styleOf(choice);
        mapWidth = map.getProperties().get("width", Integer.class) * map.getProperties().get("tilewidth", Integer.class);
        mapHeight = map.getProperties().get("height", Integer.class) * map.getProperties().get("tileheight", Integer.class);
        findLights(map);

        portals = new Rectangle[goals.size()];
        portalColors = new Color[goals.size()];
        int i = 0;
        for (Map.Entry<PlayerId, Box> goal : goals.entrySet()) {
            Box zone = goal.getValue();
            portals[i] = new Rectangle(zone.x(), zone.y(), zone.width(), zone.height());
            portalColors[i] = Palette.of(goal.getKey());
            i++;
        }
        sparkX = new float[portals.length][PORTAL_SPARKS];
        sparkY = new float[portals.length][PORTAL_SPARKS];
        sparkSpeed = new float[portals.length][PORTAL_SPARKS];
        for (int p = 0; p < portals.length; p++) {
            for (int s = 0; s < PORTAL_SPARKS; s++) {
                resetSpark(p, s, MathUtils.random(mapHeight));
            }
        }
    }

    private static Style styleOf(MapChoice choice) {
        return switch (choice) {
            case CHATEAU -> new Style(Color.valueOf("ff9a3c"), Color.valueOf("ffd9a0"), Color.valueOf("3a2218"),
                    0.20f, 0.10f, 70f, false);
            case CRYPTE -> new Style(Color.valueOf("63ff9e"), Color.valueOf("b6ffd0"), Color.valueOf("1d3b2b"),
                    0.42f, 0.07f, -40f, false);
            case DONJON -> new Style(Color.valueOf("ffb46a"), Color.valueOf("c6d6ff"), Color.valueOf("1a2140"),
                    0.28f, 0.13f, 110f, true);
        };
    }

    /** Repère les tuiles animées du tileset « anim » : torches (0-11), lanternes (12-15), cristaux (16+). */
    private void findLights(TiledMap map) {
        TiledMapTileSet anim = map.getTileSets().getTileSet("anim");
        if (anim == null) return;
        Integer firstGid = anim.getProperties().get("firstgid", Integer.class);
        if (firstGid == null) return;
        int tileW = map.getProperties().get("tilewidth", Integer.class);
        int tileH = map.getProperties().get("tileheight", Integer.class);
        for (MapLayer layer : map.getLayers()) {
            if (!(layer instanceof TiledMapTileLayer tiles) || !layer.isVisible()) continue;
            for (int x = 0; x < tiles.getWidth(); x++) {
                for (int y = 0; y < tiles.getHeight(); y++) {
                    TiledMapTileLayer.Cell cell = tiles.getCell(x, y);
                    if (cell == null || cell.getTile() == null) continue;
                    TiledMapTile tile = cell.getTile();
                    int local = tile.getId() - firstGid;
                    if (local < 0 || local > 40) continue;
                    float px = x * tileW + tileW / 2f;
                    float py = y * tileH;
                    float phase = MathUtils.random(MathUtils.PI2);
                    if (local < 12) {
                        lights.add(new Light(px, py + 24f, LightKind.TORCH, phase));      // flamme en haut de 32 px
                    } else if (local < 16) {
                        lights.add(new Light(px, py + 30f, LightKind.LANTERN, phase));    // lanterne de 48 px
                    } else {
                        lights.add(new Light(px - 4f, py + 5f, LightKind.CRYSTAL, phase)); // cristal de 8 x 9
                    }
                }
            }
        }
    }

    private void resetSpark(int portal, int spark, float y) {
        Rectangle r = portals[portal];
        sparkX[portal][spark] = r.x + MathUtils.random(r.width);
        sparkY[portal][spark] = y;
        sparkSpeed[portal][spark] = MathUtils.random(18f, 55f);
    }

    /** À appeler hors pause. */
    public void update(float delta) {
        time += delta;
        for (int p = 0; p < portals.length; p++) {
            for (int s = 0; s < PORTAL_SPARKS; s++) {
                sparkY[p][s] += sparkSpeed[p][s] * delta;
                if (sparkY[p][s] > portals[p].y + portals[p].height) resetSpark(p, s, portals[p].y);
            }
        }
        if (style.lightning()) {
            lightning = Math.max(0f, lightning - delta * 3.5f);
            lightningTimer -= delta;
            if (lightningTimer <= 0f) {
                lightning = 1f;
                lightningEcho = 0.18f;
                lightningTimer = MathUtils.random(5f, 11f);
            }
            if (lightningEcho > 0f) {
                lightningEcho -= delta;
                if (lightningEcho <= 0f) lightning = Math.max(lightning, 0.7f);
            }
        }
    }

    /** Lumières, rayons et portails : après le décor arrière, avant les combattants. */
    public void drawBehind(ShapeRenderer shapes, OrthographicCamera camera) {
        float halfW = camera.viewportWidth * camera.zoom / 2f;
        float left = camera.position.x - halfW - 64f;
        float right = camera.position.x + halfW + 64f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE);   // additif : la lumière s'ajoute au décor
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);

        drawShafts(shapes, left, right);
        for (Light light : lights) {
            if (light.x() < left || light.x() > right) continue;
            drawLight(shapes, light);
        }
        for (int p = 0; p < portals.length; p++) {
            Rectangle r = portals[p];
            if (r.x + r.width < left || r.x > right) continue;
            drawPortal(shapes, p);
        }

        shapes.end();
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    /** Bruit doux fait de sinus : vacillement naturel des flammes. */
    private float flicker(float phase, float speed) {
        return 0.75f + 0.12f * MathUtils.sin(time * 7.1f * speed + phase)
                + 0.08f * MathUtils.sin(time * 13.7f * speed + phase * 2.3f)
                + 0.05f * MathUtils.sin(time * 23.3f * speed + phase * 0.7f);
    }

    private void drawLight(ShapeRenderer shapes, Light light) {
        Color c = style.glow();
        switch (light.kind()) {
            case TORCH, LANTERN -> {
                float f = flicker(light.phase(), light.kind() == LightKind.TORCH ? 1f : 0.6f);
                float base = light.kind() == LightKind.TORCH ? 56f : 44f;
                // Couronnes concentriques : un dégradé radial en pixel art.
                for (int ring = 6; ring >= 1; ring--) {
                    float radius = base * f * ring / 6f;
                    float alpha = 0.045f + 0.02f * (6 - ring);
                    shapes.setColor(c.r, c.g, c.b, alpha * f);
                    shapes.circle(light.x(), light.y(), radius, 24);
                }
                // Coeur presque blanc de la flamme.
                shapes.setColor(1f, 0.95f, 0.8f, 0.35f * f);
                shapes.circle(light.x(), light.y(), 4f * f, 12);
                // Flaque de lumière projetée au sol, sous la torche.
                shapes.setColor(c.r, c.g, c.b, 0.05f * f);
                shapes.ellipse(light.x() - 30f * f, light.y() - 40f, 60f * f, 10f, 16);
            }
            case CRYSTAL -> {
                float pulse = 0.5f + 0.5f * MathUtils.sin(time * 3f + light.phase());
                shapes.setColor(0.6f, 0.9f, 1f, 0.10f + 0.12f * pulse);
                shapes.circle(light.x(), light.y(), 10f + 6f * pulse, 16);
                // Étoile à quatre branches qui scintille.
                float len = 3f + 6f * pulse;
                shapes.setColor(0.9f, 1f, 1f, 0.5f * pulse);
                shapes.rect(light.x() - len, light.y() - 0.5f, len * 2f, 1f);
                shapes.rect(light.x() - 0.5f, light.y() - len, 1f, len * 2f);
            }
        }
    }

    /** Larges faisceaux obliques, très transparents, qui respirent lentement. */
    private void drawShafts(ShapeRenderer shapes, float left, float right) {
        Color c = style.shaft();
        float spacing = 360f;
        int first = (int) Math.floor(left / spacing) - 1;
        int last = (int) Math.ceil(right / spacing) + 1;
        for (int i = first; i <= last; i++) {
            float seed = i * 12.9898f;
            float topX = i * spacing + 120f * (0.5f + 0.5f * MathUtils.sin(seed));
            float topW = 18f + 14f * (0.5f + 0.5f * MathUtils.sin(seed * 1.7f));
            float bottomW = topW * 3.2f;
            float breath = 0.6f + 0.4f * MathUtils.sin(time * 0.6f + seed);
            float a = style.shaftAlpha() * breath;
            float top = mapHeight;
            float bottom = mapHeight * 0.12f;
            float bx = topX + style.shaftSlant();
            Color topColor = scratchA.set(c.r, c.g, c.b, a);
            Color bottomColor = scratchB.set(c.r, c.g, c.b, 0f);
            shapes.triangle(topX, top, topX + topW, top, bx + bottomW, bottom, topColor, topColor, bottomColor);
            shapes.triangle(topX, top, bx + bottomW, bottom, bx, bottom, topColor, bottomColor, bottomColor);
        }
    }

    /** Colonne de lumière dorée et étincelles qui montent : l'arrivée se voit de loin. */
    private void drawPortal(ShapeRenderer shapes, int p) {
        Rectangle r = portals[p];
        Color c = portalColors[p];
        float pulse = 0.7f + 0.3f * MathUtils.sin(time * 2.4f + p);
        Color clear = scratchA.set(c.r, c.g, c.b, 0f);
        Color strong = scratchB.set(c.r, c.g, c.b, 0.30f * pulse);
        // Le côté qui touche le bord de la map est le plus lumineux, l'autre s'efface.
        boolean edgeOnRight = r.x + r.width >= mapWidth - 1f;
        Color inner = edgeOnRight ? clear : strong;
        Color outer = edgeOnRight ? strong : clear;
        shapes.rect(r.x, r.y, r.width, r.height, inner, outer, outer, inner);
        // Halo au sol.
        shapes.setColor(c.r, c.g, c.b, 0.12f * pulse);
        shapes.ellipse(r.x - 20f, 40f, r.width + 40f, 24f, 20);
        // Anneaux qui montent dans la colonne.
        for (int k = 0; k < 3; k++) {
            float ringY = ((time * 50f + k * mapHeight / 3f) % mapHeight);
            float fade = 1f - ringY / mapHeight;
            shapes.setColor(c.r, c.g, c.b, 0.25f * fade);
            shapes.rect(r.x + 4f, r.y + ringY, r.width - 8f, 2f);
        }
        for (int s = 0; s < PORTAL_SPARKS; s++) {
            float fade = 1f - (sparkY[p][s] - r.y) / r.height;
            float tw = 0.5f + 0.5f * MathUtils.sin(time * 9f + s);
            shapes.setColor(Math.min(1f, c.r + 0.2f), Math.min(1f, c.g + 0.2f), Math.min(1f, c.b + 0.2f),
                    0.8f * fade * tw);
            float size = s % 5 == 0 ? 2f : 1f;
            shapes.rect(Math.round(sparkX[p][s]), Math.round(sparkY[p][s]), size, size);
        }
    }

    /** Brume, éclairs et vignettage : après le décor avant, avant l'interface. */
    public void drawFront(ShapeRenderer shapes, OrthographicCamera camera) {
        float w = camera.viewportWidth * camera.zoom;
        float h = camera.viewportHeight * camera.zoom;
        float left = camera.position.x - w / 2f;
        float bottom = camera.position.y - h / 2f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);

        drawFog(shapes, left, w);

        // Vignettage : bords assombris, le regard reste sur le duel.
        Color dark = scratchA.set(0f, 0f, 0f, 0.55f);
        Color none = scratchB.set(0f, 0f, 0f, 0f);
        float side = w * 0.16f;
        shapes.rect(left, bottom, side, h, dark, none, none, dark);
        shapes.rect(left + w - side, bottom, side, h, none, dark, dark, none);
        float band = h * 0.18f;
        shapes.rect(left, bottom + h - band, w, band, none, none, dark, dark);
        shapes.rect(left, bottom, w, band * 0.7f, dark, dark, none, none);

        if (lightning > 0f) {
            shapes.setColor(0.75f, 0.82f, 1f, 0.55f * lightning);
            shapes.rect(left, bottom, w, h);
        }
        shapes.end();
    }

    /** Nappes de brume faites d'ellipses qui dérivent à deux vitesses (parallaxe). */
    private void drawFog(ShapeRenderer shapes, float left, float viewWidth) {
        Color c = style.fog();
        float density = style.fogDensity();
        for (int layer = 0; layer < 2; layer++) {
            float speed = layer == 0 ? 8f : 18f;
            float spacing = layer == 0 ? 90f : 60f;
            float baseY = layer == 0 ? 52f : 34f;
            float offset = (time * speed) % spacing;
            int count = (int) (viewWidth / spacing) + 3;
            float start = (float) Math.floor(left / spacing) * spacing - spacing;
            for (int i = 0; i < count; i++) {
                float x = start + i * spacing + offset;
                float seed = (float) Math.floor((x - offset) / spacing) * 3.13f;
                float wobble = MathUtils.sin(time * 0.5f + seed);
                float ew = spacing * (1.8f + 0.4f * MathUtils.sin(seed));
                float eh = 22f + 8f * wobble;
                shapes.setColor(c.r, c.g, c.b, density * (layer == 0 ? 0.35f : 0.5f));
                shapes.ellipse(x - ew / 2f, baseY - eh / 2f + 4f * wobble, ew, eh, 20);
            }
        }
    }
}
