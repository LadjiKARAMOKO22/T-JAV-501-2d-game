package com.thronerush.view.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.thronerush.config.MapChoice;

/**
 * Identité visuelle d'une map : teinte des tuiles, dégradé de couleur posé sur le décor
 * et particules d'ambiance (braises, feux follets, poussière).
 * Les maps partagent le même tileset ; c'est cette ambiance qui les distingue.
 * Les combattants ne sont pas teintés : le dégradé est dessiné sous eux, les particules par-dessus le décor.
 */
public class ArenaAmbience {
    /** Mouvement des particules. */
    private enum Drift {
        /** Braises qui montent en ondulant. */
        RISE,
        /** Feux follets qui dérivent à l'horizontale, dans le bas de la vue. */
        FLOAT,
        /** Poussière qui tombe en ondulant. */
        FALL
    }

    /**
     * Réglages d'une ambiance.
     *
     * @param tint teinte multiplicative des tuiles
     * @param gradeTop couleur du dégradé en haut de la vue
     * @param gradeBottom couleur du dégradé en bas de la vue
     * @param particle couleur des particules
     * @param accent couleur d'accent de la map, pour l'interface
     * @param drift mouvement des particules
     * @param count nombre de particules
     * @param mood courte description de l'ambiance, affichée dans le choix de map
     */
    private record Look(Color tint, Color gradeTop, Color gradeBottom, Color particle, Color accent,
                        Drift drift, int count, String mood) {
    }

    /** Réglages de la map choisie. */
    private final Look look;
    /** Largeur de la vue où vivent les particules, en pixels de map. */
    private final float width;
    /** Hauteur de la vue où vivent les particules, en pixels de map. */
    private final float height;
    /** Abscisse de chaque particule, relative au bord gauche de la vue. */
    private final float[] x;
    /** Ordonnée de chaque particule, relative au bas de la vue. */
    private final float[] y;
    /** Vitesse propre de chaque particule, en pixels par seconde. */
    private final float[] speed;
    /** Décalage de l'ondulation de chaque particule, en radians. */
    private final float[] phase;
    /** Taille de chaque particule, 1 ou 2 pixels. */
    private final float[] size;
    /** Secondes d'animation écoulées, hors pause. */
    private float time;

    /**
     * Crée l'ambiance d'une map et répartit ses particules au hasard dans la vue.
     *
     * @param choice map dont on veut l'ambiance
     * @param width  largeur de la vue où les particules vivent, en pixels de map
     * @param height hauteur de cette vue
     */
    public ArenaAmbience(MapChoice choice, float width, float height) {
        this.look = lookOf(choice);
        this.width = width;
        this.height = height;
        int n = look.count();
        x = new float[n];
        y = new float[n];
        speed = new float[n];
        phase = new float[n];
        size = new float[n];
        for (int i = 0; i < n; i++) {
            x[i] = MathUtils.random(width);
            y[i] = look.drift() == Drift.FLOAT ? MathUtils.random(height * 0.6f) : MathUtils.random(height);
            speed[i] = MathUtils.random(10f, 28f);
            phase[i] = MathUtils.random(MathUtils.PI2);
            size[i] = MathUtils.randomBoolean(0.25f) ? 2f : 1f;
        }
    }

    /**
     * Réglages visuels propres à chaque map.
     *
     * @param choice map jouée
     * @return son ambiance
     */
    private static Look lookOf(MapChoice choice) {
        return switch (choice) {
            // Torches : pierre réchauffée, lueur orangée au ras du sol, braises qui montent.
            case CHATEAU -> new Look(new Color(1f, 0.86f, 0.70f, 1f),
                    new Color(0.10f, 0.03f, 0.02f, 0.35f), new Color(1f, 0.42f, 0.08f, 0.20f),
                    Color.valueOf("ffb347"), Color.valueOf("f2a24a"), Drift.RISE, 40, "TORCHES ET PIERRE CHAUDE");
            // Crypte : vert maladif, brume au sol, feux follets qui flottent.
            case CRYPTE -> new Look(new Color(0.70f, 0.95f, 0.78f, 1f),
                    new Color(0.02f, 0.06f, 0.04f, 0.40f), new Color(0.30f, 1f, 0.55f, 0.18f),
                    Color.valueOf("9dffbe"), Color.valueOf("6fe3a0"), Drift.FLOAT, 24, "BRUME ET FEUX FOLLETS");
            // Donjon : clair de lune froid venu d'en haut, poussière qui tombe.
            case DONJON -> new Look(new Color(0.70f, 0.78f, 1f, 1f),
                    new Color(0.55f, 0.70f, 1f, 0.16f), new Color(0.02f, 0.03f, 0.12f, 0.40f),
                    Color.valueOf("d4e0ff"), Color.valueOf("8fb0ff"), Drift.FALL, 56, "CLAIR DE LUNE ET POUSSIERE");
        };
    }

    /** {@return couleur à poser sur le batch du rendu de map (teinte multiplicative des tuiles)} */
    public Color tint() {
        return look.tint();
    }

    /** {@return couleur d'accent de la map, pour l'interface} */
    public Color accent() {
        return look.accent();
    }

    /** {@return courte description de l'ambiance} */
    public String mood() {
        return look.mood();
    }

    /**
     * Fait vivre les particules ; à ne pas appeler pendant la pause.
     *
     * @param delta secondes écoulées depuis l'image précédente
     */
    public void update(float delta) {
        time += delta;
        for (int i = 0; i < x.length; i++) {
            switch (look.drift()) {
                case RISE -> {
                    y[i] += speed[i] * delta;
                    x[i] += MathUtils.sin(time * 1.3f + phase[i]) * 6f * delta;
                    if (y[i] > height) respawn(i, -2f);
                }
                case FLOAT -> {
                    x[i] += speed[i] * 0.4f * delta;
                    y[i] += MathUtils.sin(time * 0.8f + phase[i]) * 8f * delta;
                    if (x[i] > width) x[i] -= width;
                }
                case FALL -> {
                    y[i] -= speed[i] * delta;
                    x[i] += MathUtils.sin(time * 0.7f + phase[i]) * 10f * delta;
                    if (y[i] < 0f) respawn(i, height + 2f);
                }
            }
        }
    }

    /**
     * Fait renaître une particule sortie de la vue, à une nouvelle abscisse.
     *
     * @param i index de la particule
     * @param startY ordonnée de départ, juste hors de la vue
     */
    private void respawn(int i, float startY) {
        x[i] = MathUtils.random(width);
        y[i] = startY;
    }

    /**
     * Dégradé de couleur sur toute la vue de la caméra : à dessiner après le décor, avant les combattants.
     *
     * @param shapes pinceau de formes, fermé
     * @param camera caméra du monde
     */
    public void drawGrade(ShapeRenderer shapes, OrthographicCamera camera) {
        float left = camera.position.x - camera.viewportWidth / 2f;
        float bottom = camera.position.y - camera.viewportHeight / 2f;
        begin(shapes, camera);
        shapes.rect(left, bottom, camera.viewportWidth, camera.viewportHeight,
                look.gradeBottom(), look.gradeBottom(), look.gradeTop(), look.gradeTop());
        shapes.end();
    }

    /**
     * Particules, en pixels nets, dans la vue de la caméra.
     *
     * @param shapes pinceau de formes, fermé
     * @param camera caméra du monde
     */
    public void drawParticles(ShapeRenderer shapes, OrthographicCamera camera) {
        float left = camera.position.x - camera.viewportWidth / 2f;
        float bottom = camera.position.y - camera.viewportHeight / 2f;
        Color c = look.particle();
        begin(shapes, camera);
        for (int i = 0; i < x.length; i++) {
            float alpha = switch (look.drift()) {
                // Les braises scintillent et s'éteignent en montant.
                case RISE -> (0.55f + 0.45f * MathUtils.sin(time * 9f + phase[i])) * (1f - 0.7f * y[i] / height);
                case FLOAT -> 0.30f + 0.30f * MathUtils.sin(time * 1.5f + phase[i]);
                case FALL -> 0.45f + 0.15f * MathUtils.sin(time * 2f + phase[i]);
            };
            shapes.setColor(c.r, c.g, c.b, MathUtils.clamp(alpha, 0f, 1f));
            float s = look.drift() == Drift.FLOAT ? size[i] + 1f : size[i];
            shapes.rect(Math.round(left + x[i]), Math.round(bottom + y[i]), s, s);
        }
        shapes.end();
    }

    /**
     * Active la transparence et ouvre le pinceau de formes dans le repère du monde.
     *
     * @param shapes pinceau de formes, fermé
     * @param camera caméra du monde
     */
    private static void begin(ShapeRenderer shapes, OrthographicCamera camera) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
    }
}
