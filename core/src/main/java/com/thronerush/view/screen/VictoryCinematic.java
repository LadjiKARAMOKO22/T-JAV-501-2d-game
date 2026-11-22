package com.thronerush.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.thronerush.model.Fighter;
import com.thronerush.model.PlayerId;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.loader.Fonts;
import com.thronerush.view.render.Celebration;
import com.thronerush.view.ui.Palette;
import com.thronerush.view.ui.UiText;

/**
 * Cinématique jouée dans l'arène dès qu'un joueur atteint son trône, avant l'écran de victoire :
 * <pre>
 * 0.00 s  flash blanc, le temps se fige, bandes noires de cinéma
 * 0.00 s  la caméra zoome sur le gagnant ; rayons de gloire derrière lui
 * 0.55 s  une couronne tombe du ciel et se pose sur sa tête (rebond)
 * 0.90 s  « VICTOIRE ! » s'écrase à l'écran : secousse, gerbe d'étincelles
 * 1.30 s  feux d'artifice et confettis, sous-titre tapé lettre à lettre
 * 2.60 s  ENTRÉE / ESPACE pour continuer (automatique à 7 s)
 * </pre>
 * Le perdant est assombri ; le modèle n'est jamais modifié.
 */
public class VictoryCinematic {
    /** Zoom final de la caméra (plus petit = plus proche). */
    private static final float ZOOM_END = 0.58f;
    /** Durée du travelling et du zoom vers le gagnant, en secondes. */
    private static final float ZOOM_TIME = 1.3f;
    /** Début de la chute de la couronne, en secondes. */
    private static final float CROWN_START = 0.55f;
    /** Moment où la couronne se pose, en secondes. */
    private static final float CROWN_LAND = 1.15f;
    /** Apparition du titre « VICTOIRE ! », en secondes. */
    private static final float TITLE_AT = 0.9f;
    /** Durée de l'arrivée du titre jusqu'à l'impact, en secondes. */
    private static final float TITLE_IN = 0.35f;
    /** Début des feux d'artifice et des confettis, en secondes. */
    private static final float FIREWORKS_AT = 1.3f;
    /** Début du sous-titre tapé lettre à lettre, en secondes. */
    private static final float SUBTITLE_AT = 1.5f;
    /** Moment à partir duquel le joueur peut passer la cinématique, en secondes. */
    private static final float SKIP_AT = 2.6f;
    /** Fin automatique de la cinématique, en secondes. */
    private static final float AUTO_END = 7f;
    /** Hauteur des bandes noires de cinéma. */
    private static final float BAR_HEIGHT = 34f;
    /** Largeur du repère de l'interface. */
    private static final float UI_W = ThroneRushGame.UI_WIDTH;
    /** Hauteur du repère de l'interface. */
    private static final float UI_H = ThroneRushGame.UI_HEIGHT;

    /** Joueur arrivé sur son trône. */
    private final PlayerId winner;
    /** Couleur du gagnant. */
    private final Color color;
    /** Feux d'artifice et confettis de l'interface. */
    private final Celebration celebration;
    /** Texte tapé lettre à lettre sous « VICTOIRE ! ». */
    private final String subtitle;
    /** Secondes écoulées depuis le début de la cinématique. */
    private float time;
    /** {@code true} une fois l'impact du titre joué (gerbes d'étincelles). */
    private boolean titleImpact;
    /** {@code true} quand l'écran suivant doit prendre le relais. */
    private boolean finished;
    /** Position de la caméra au moment de la victoire, point de départ du travelling. */
    private float startX = Float.NaN;
    /** Ordonnée de la caméra au moment de la victoire. */
    private float startY;

    /**
     * Prépare la cinématique ; elle démarre à la première mise à jour.
     *
     * @param winner joueur arrivé sur son trône
     * @param subtitle texte tapé lettre à lettre sous « VICTOIRE ! » (manche gagnée ou match gagné)
     */
    public VictoryCinematic(PlayerId winner, String subtitle) {
        this.winner = winner;
        this.color = new Color(Palette.of(winner));
        this.celebration = new Celebration(UI_W, UI_H, color).interval(0.35f);
        this.subtitle = subtitle;
    }

    /** {@return joueur arrivé sur son trône} */
    public PlayerId getWinner() {
        return winner;
    }

    /** {@return true quand l'écran de victoire doit prendre le relais} */
    public boolean isFinished() {
        return finished;
    }

    /**
     * Fait avancer la cinématique ; Entrée, Espace ou J la terminent après {@link #SKIP_AT}.
     *
     * @param delta secondes écoulées depuis l'image précédente
     */
    public void update(float delta) {
        time += delta;
        if (!titleImpact && time >= TITLE_AT + TITLE_IN) {
            titleImpact = true;
            celebration.burst(UI_W / 2f, UI_H - 120f, 160, 150f);
            celebration.burst(UI_W * 0.25f, UI_H - 130f, 60, 90f);
            celebration.burst(UI_W * 0.75f, UI_H - 130f, 60, 90f);
        }
        if (time >= FIREWORKS_AT) celebration.fireworks(true).confetti(true);
        celebration.update(delta);
        boolean skip = Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
                || Gdx.input.isKeyJustPressed(Input.Keys.J);
        if ((time >= SKIP_AT && skip) || time >= AUTO_END) finished = true;
    }

    /**
     * Travelling et zoom vers le gagnant, plus une secousse à l'impact du titre.
     *
     * @param camera caméra du monde, modifiée puis mise à jour
     * @param winner combattant du gagnant
     */
    public void applyCamera(OrthographicCamera camera, Fighter winner) {
        if (Float.isNaN(startX)) {
            startX = camera.position.x;
            startY = camera.position.y;
        }
        float k = Interpolation.pow3Out.apply(MathUtils.clamp(time / ZOOM_TIME, 0f, 1f));
        camera.zoom = MathUtils.lerp(1f, ZOOM_END, k);
        float halfH = camera.viewportHeight * camera.zoom / 2f;
        float targetY = MathUtils.clamp(winner.getY() + 40f, halfH, camera.viewportHeight - halfH);
        camera.position.x = MathUtils.lerp(startX, winner.getX(), k);
        camera.position.y = MathUtils.lerp(startY, targetY, k);
        float shake = time - (TITLE_AT + TITLE_IN);
        if (shake >= 0f && shake < 0.35f) {
            float amount = 4f * (1f - shake / 0.35f);
            camera.position.x += MathUtils.random(-amount, amount);
            camera.position.y += MathUtils.random(-amount, amount);
        }
        camera.update();
    }

    /**
     * Couleur du batch pour un combattant : le perdant passe dans l'ombre.
     *
     * @param player joueur du combattant à dessiner
     * @param out couleur réutilisée pour le résultat
     * @return {@code out}, blanc pour le gagnant, assombri pour le perdant
     */
    public Color tintFor(PlayerId player, Color out) {
        if (player == winner) return out.set(Color.WHITE);
        float k = MathUtils.clamp(time / 0.8f, 0f, 1f);
        return out.set(MathUtils.lerp(1f, 0.35f, k), MathUtils.lerp(1f, 0.35f, k), MathUtils.lerp(1f, 0.45f, k), 1f);
    }

    /**
     * Rayons de gloire tournants derrière le gagnant, en coordonnées monde, avant les combattants.
     *
     * @param shapes pinceau de formes, fermé
     * @param camera caméra du monde
     * @param winner combattant du gagnant
     */
    public void drawBehindWinner(ShapeRenderer shapes, OrthographicCamera camera, Fighter winner) {
        float grow = Interpolation.swingOut.apply(MathUtils.clamp((time - 0.2f) / 0.8f, 0f, 1f));
        if (grow <= 0f) return;
        float cx = winner.getX();
        float cy = winner.getY() + 22f;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        int rays = 14;
        float length = 260f * grow;
        float spread = MathUtils.PI2 / rays * 0.32f;
        Color center = new Color(color.r, color.g, color.b, 0.30f);
        Color edge = new Color(color.r, color.g, color.b, 0f);
        for (int i = 0; i < rays; i++) {
            float a = time * 0.35f + i * MathUtils.PI2 / rays;
            float len = length * (0.8f + 0.2f * MathUtils.sin(time * 3f + i));
            shapes.triangle(cx, cy,
                    cx + MathUtils.cos(a - spread) * len, cy + MathUtils.sin(a - spread) * len,
                    cx + MathUtils.cos(a + spread) * len, cy + MathUtils.sin(a + spread) * len,
                    center, edge, edge);
        }
        // Aura qui pulse autour du corps.
        float pulse = 0.8f + 0.2f * MathUtils.sin(time * 6f);
        for (int ring = 5; ring >= 1; ring--) {
            shapes.setColor(color.r, color.g, color.b, 0.07f * pulse);
            shapes.circle(cx, cy, 9f * ring * grow * pulse, 28);
        }
        shapes.end();
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    /**
     * Couronne qui tombe sur la tête du gagnant, en coordonnées monde, après les combattants.
     *
     * @param shapes pinceau de formes, fermé
     * @param camera caméra du monde
     * @param winner combattant du gagnant
     */
    public void drawCrown(ShapeRenderer shapes, OrthographicCamera camera, Fighter winner) {
        if (time < CROWN_START) return;
        float k = MathUtils.clamp((time - CROWN_START) / (CROWN_LAND - CROWN_START), 0f, 1f);
        float headY = winner.getY() + 44f;
        float bob = k >= 1f ? MathUtils.sin(time * 3f) * 1.5f : 0f;
        float y = MathUtils.lerp(headY + 160f, headY, Interpolation.bounceOut.apply(k)) + bob;
        float x = Math.round(winner.getX() - 7f);
        y = Math.round(y);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        Color gold = Color.valueOf("ffd23f");
        Color shade = Color.valueOf("c48a12");
        // Bandeau, puis trois pointes : dessin pixel art de 14 x 10.
        shapes.setColor(shade);
        shapes.rect(x, y, 14f, 2f);
        shapes.setColor(gold);
        shapes.rect(x, y + 2f, 14f, 3f);
        shapes.rect(x, y + 5f, 2f, 3f);
        shapes.rect(x + 6f, y + 5f, 2f, 5f);
        shapes.rect(x + 12f, y + 5f, 2f, 3f);
        shapes.rect(x + 2f, y + 5f, 1f, 1f);
        shapes.rect(x + 11f, y + 5f, 1f, 1f);
        shapes.rect(x + 5f, y + 5f, 1f, 2f);
        shapes.rect(x + 8f, y + 5f, 1f, 2f);
        // Pierres précieuses.
        shapes.setColor(Color.valueOf("ff3b5c"));
        shapes.rect(x + 6f, y + 3f, 2f, 1f);
        shapes.setColor(Color.valueOf("4fd8ff"));
        shapes.rect(x + 2f, y + 3f, 1f, 1f);
        shapes.rect(x + 11f, y + 3f, 1f, 1f);
        shapes.end();

        // Éclat qui tourne sur la couronne posée.
        if (k >= 1f) {
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            float glint = (time * 0.8f) % 1f;
            float len = 5f * MathUtils.sin(glint * MathUtils.PI);
            shapes.setColor(1f, 1f, 0.9f, 0.9f);
            shapes.rect(x + 7f - len, y + 9.5f, len * 2f, 1f);
            shapes.rect(x + 6.5f, y + 10f - len, 1f, len * 2f);
            shapes.end();
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }
    }

    /**
     * Interface de la cinématique (repère 640 x 368) : bandes, flash, titre, feux d'artifice.
     *
     * @param batch pinceau de sprites, fermé et projeté dans le repère de l'interface
     * @param shapes pinceau de formes, fermé et projeté dans le repère de l'interface
     * @param fonts polices du jeu
     */
    public void drawUi(SpriteBatch batch, ShapeRenderer shapes, Fonts fonts) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        celebration.draw(shapes);

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        // Bandes noires de cinéma.
        float bars = BAR_HEIGHT * Interpolation.pow2Out.apply(MathUtils.clamp(time / 0.6f, 0f, 1f));
        shapes.setColor(0f, 0f, 0f, 1f);
        shapes.rect(0f, 0f, UI_W, bars);
        shapes.rect(0f, UI_H - bars, UI_W, bars);
        // Liseré à la couleur du gagnant.
        shapes.setColor(color.r, color.g, color.b, 0.8f);
        shapes.rect(0f, bars, UI_W, 1f);
        shapes.rect(0f, UI_H - bars - 1f, UI_W, 1f);
        // Flash blanc au moment où le trône est atteint, puis à l'impact du titre.
        float flash = Math.max(0f, 1f - time / 0.25f);
        float impact = time - (TITLE_AT + TITLE_IN);
        if (impact >= 0f) flash = Math.max(flash, 0.6f * Math.max(0f, 1f - impact / 0.2f));
        if (flash > 0f) {
            shapes.setColor(1f, 0.98f, 0.9f, flash);
            shapes.rect(0f, 0f, UI_W, UI_H);
        }
        shapes.end();

        batch.begin();
        if (time >= TITLE_AT) drawTitle(batch, fonts.title());
        if (time >= SUBTITLE_AT) {
            int letters = Math.min(subtitle.length(), (int) ((time - SUBTITLE_AT) * 28f));
            UiText.drawCentered(batch, fonts.medium(), subtitle.substring(0, letters), color,
                    UI_W / 2f, UI_H - 150f);
        }
        if (time >= SKIP_AT && ((int) (time * 2.5f)) % 2 == 0) {
            UiText.drawCentered(batch, fonts.small(), "ENTREE : CONTINUER", Palette.TEXT, UI_W / 2f, 22f);
        }
        batch.end();
    }

    /**
     * « VICTOIRE ! » arrive en grand puis s'écrase à sa taille, avec une ombre colorée.
     *
     * @param batch pinceau de sprites, ouvert
     * @param font police du titre ; son échelle est rétablie après le dessin
     */
    private void drawTitle(SpriteBatch batch, BitmapFont font) {
        float k = MathUtils.clamp((time - TITLE_AT) / TITLE_IN, 0f, 1f);
        float scale = MathUtils.lerp(4f, 1f, Interpolation.pow3In.apply(k));
        // Après l'impact, le titre respire doucement.
        if (k >= 1f) scale = 1f + 0.04f * MathUtils.sin((time - TITLE_AT) * 4f);
        float alpha = MathUtils.clamp(k * 2f, 0f, 1f);
        float oldX = font.getData().scaleX;
        float oldY = font.getData().scaleY;
        font.getData().setScale(oldX * scale, oldY * scale);
        float top = UI_H - 96f + font.getCapHeight() / 2f;
        Color glow = new Color(color.r, color.g, color.b, alpha * 0.6f);
        UiText.drawCentered(batch, font, "VICTOIRE !", glow, UI_W / 2f + 3f, top - 3f);
        Color main = new Color(1f, 0.97f, 0.85f, alpha);
        UiText.drawCentered(batch, font, "VICTOIRE !", main, UI_W / 2f, top);
        font.getData().setScale(oldX, oldY);
    }
}
