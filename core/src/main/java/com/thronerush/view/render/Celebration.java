package com.thronerush.view.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Feux d'artifice et pluie de confettis, en pixels nets, dans un repère de taille fixe (celui de l'interface).
 * Toutes les particules vivent dans des tableaux préalloués : aucune allocation pendant la fête.
 * Utilisée par la cinématique de victoire et par l'écran de victoire.
 */
public class Celebration {
    private static final int MAX_SPARKS = 900;
    private static final int MAX_ROCKETS = 8;
    private static final int CONFETTI = 140;
    private static final float GRAVITY = -60f;

    private final float width;
    private final float height;
    /** Couleur dominante (celle du gagnant) ; les autres couleurs l'accompagnent. */
    private final Color main;
    private final Color[] colors;

    // Étincelles d'explosion.
    private final float[] sx = new float[MAX_SPARKS];
    private final float[] sy = new float[MAX_SPARKS];
    private final float[] svx = new float[MAX_SPARKS];
    private final float[] svy = new float[MAX_SPARKS];
    private final float[] slife = new float[MAX_SPARKS];
    private final float[] smax = new float[MAX_SPARKS];
    private final int[] scolor = new int[MAX_SPARKS];
    private int nextSpark;

    // Fusées qui montent avant d'exploser.
    private final float[] rx = new float[MAX_ROCKETS];
    private final float[] ry = new float[MAX_ROCKETS];
    private final float[] rvy = new float[MAX_ROCKETS];
    private final float[] rfuse = new float[MAX_ROCKETS];
    private final boolean[] ralive = new boolean[MAX_ROCKETS];

    // Confettis qui tombent en tournoyant.
    private final float[] cx = new float[CONFETTI];
    private final float[] cy = new float[CONFETTI];
    private final float[] cvy = new float[CONFETTI];
    private final float[] cphase = new float[CONFETTI];
    private final int[] ccolor = new int[CONFETTI];

    private float launchTimer;
    private float time;
    private boolean confettiOn;
    private boolean fireworksOn;
    /** Intervalle moyen entre deux fusées. */
    private float launchInterval = 0.45f;

    public Celebration(float width, float height, Color main) {
        this.width = width;
        this.height = height;
        this.main = new Color(main);
        this.colors = new Color[] {
                this.main, Color.valueOf("fff3c4"), Color.valueOf("ff5d73"),
                Color.valueOf("7dff9a"), Color.valueOf("8fd3ff"), Color.valueOf("ffd23f")
        };
        for (int i = 0; i < CONFETTI; i++) {
            cx[i] = MathUtils.random(width);
            cy[i] = height + MathUtils.random(height);
            cvy[i] = MathUtils.random(25f, 60f);
            cphase[i] = MathUtils.random(MathUtils.PI2);
            ccolor[i] = MathUtils.random(colors.length - 1);
        }
    }

    /** Lance ou arrête les fusées automatiques. */
    public Celebration fireworks(boolean on) {
        fireworksOn = on;
        return this;
    }

    /** Lance ou arrête la pluie de confettis. */
    public Celebration confetti(boolean on) {
        confettiOn = on;
        return this;
    }

    public Celebration interval(float seconds) {
        launchInterval = seconds;
        return this;
    }

    /** Explosion immédiate à la position donnée (pour un impact). */
    public void burst(float x, float y, int count, float power) {
        for (int i = 0; i < count; i++) {
            float angle = MathUtils.random(MathUtils.PI2);
            // Racine : les étincelles remplissent un disque, pas seulement un anneau.
            float speed = power * (0.35f + 0.65f * (float) Math.sqrt(MathUtils.random()));
            int k = nextSpark;
            nextSpark = (nextSpark + 1) % MAX_SPARKS;
            sx[k] = x;
            sy[k] = y;
            svx[k] = MathUtils.cos(angle) * speed;
            svy[k] = MathUtils.sin(angle) * speed;
            smax[k] = MathUtils.random(0.9f, 1.6f);
            slife[k] = smax[k];
            // Une explosion sur deux prend la couleur du gagnant.
            scolor[k] = MathUtils.randomBoolean(0.55f) ? 0 : MathUtils.random(colors.length - 1);
        }
    }

    private void launchRocket() {
        for (int i = 0; i < MAX_ROCKETS; i++) {
            if (!ralive[i]) {
                ralive[i] = true;
                rx[i] = MathUtils.random(width * 0.12f, width * 0.88f);
                ry[i] = 0f;
                rvy[i] = MathUtils.random(220f, 300f);
                rfuse[i] = MathUtils.random(0.7f, 1.1f);
                return;
            }
        }
    }

    public void update(float delta) {
        time += delta;
        if (fireworksOn) {
            launchTimer -= delta;
            if (launchTimer <= 0f) {
                launchRocket();
                launchTimer = launchInterval * MathUtils.random(0.6f, 1.4f);
            }
        }
        for (int i = 0; i < MAX_ROCKETS; i++) {
            if (!ralive[i]) continue;
            ry[i] += rvy[i] * delta;
            rvy[i] += GRAVITY * 1.5f * delta;
            rfuse[i] -= delta;
            if (rfuse[i] <= 0f) {
                ralive[i] = false;
                burst(rx[i], ry[i], MathUtils.random(70, 110), MathUtils.random(70f, 110f));
            }
        }
        for (int i = 0; i < MAX_SPARKS; i++) {
            if (slife[i] <= 0f) continue;
            slife[i] -= delta;
            svy[i] += GRAVITY * delta;
            // Freinage de l'air : la gerbe s'ouvre puis retombe doucement.
            float drag = 1f - 1.6f * delta;
            svx[i] *= drag;
            svy[i] *= drag;
            sx[i] += svx[i] * delta;
            sy[i] += svy[i] * delta;
        }
        if (confettiOn) {
            for (int i = 0; i < CONFETTI; i++) {
                cy[i] -= cvy[i] * delta;
                cx[i] += MathUtils.sin(time * 2.2f + cphase[i]) * 22f * delta;
                if (cy[i] < -4f) {
                    cy[i] = height + MathUtils.random(20f);
                    cx[i] = MathUtils.random(width);
                }
            }
        }
    }

    /** Dessine en mélange additif (lumineux). Le projection matrix du ShapeRenderer doit déjà être posé. */
    public void draw(ShapeRenderer shapes) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        if (confettiOn) {
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            for (int i = 0; i < CONFETTI; i++) {
                Color c = colors[ccolor[i]];
                // La largeur oscille : le confetti semble tourner sur lui-même.
                float w = Math.abs(MathUtils.sin(time * 6f + cphase[i])) * 3f + 1f;
                shapes.setColor(c.r, c.g, c.b, 0.95f);
                shapes.rect(Math.round(cx[i]), Math.round(cy[i]), Math.round(w), 2f);
            }
        }
        shapes.end();

        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < MAX_ROCKETS; i++) {
            if (!ralive[i]) continue;
            shapes.setColor(1f, 0.9f, 0.6f, 1f);
            shapes.rect(Math.round(rx[i]), Math.round(ry[i]), 2f, 3f);
            // Traînée de la fusée.
            for (int t = 1; t <= 5; t++) {
                shapes.setColor(1f, 0.6f, 0.2f, 0.6f - t * 0.1f);
                shapes.rect(Math.round(rx[i] + MathUtils.random(-1, 1)), Math.round(ry[i] - t * 4f), 1f, 3f);
            }
        }
        for (int i = 0; i < MAX_SPARKS; i++) {
            if (slife[i] <= 0f) continue;
            float k = slife[i] / smax[i];
            Color c = colors[scolor[i]];
            // Scintillement en fin de vie.
            float flicker = k < 0.35f ? (MathUtils.randomBoolean(0.5f) ? 1f : 0.2f) : 1f;
            float a = MathUtils.clamp(k * 1.3f, 0f, 1f) * flicker;
            float s = k > 0.6f ? 2f : 1f;
            // Halo doux puis coeur blanc chaud.
            shapes.setColor(c.r, c.g, c.b, a * 0.35f);
            shapes.rect(Math.round(sx[i]) - 1f, Math.round(sy[i]) - 1f, s + 2f, s + 2f);
            shapes.setColor(Math.min(1f, c.r + 0.3f), Math.min(1f, c.g + 0.3f), Math.min(1f, c.b + 0.3f), a);
            shapes.rect(Math.round(sx[i]), Math.round(sy[i]), s, s);
        }
        shapes.end();
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }
}
