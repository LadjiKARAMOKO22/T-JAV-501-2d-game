package com.thronerush.view.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.thronerush.config.GameConfig;
import com.thronerush.model.PlayerId;
import com.thronerush.rules.Match;
import com.thronerush.view.loader.Fonts;

/**
 * HUD minimal du match, lu depuis {@link Match} :
 * <ul>
 *   <li>indicateur des 7 écrans en haut, l'écran courant rempli de la couleur du prioritaire ;</li>
 *   <li>flèche « GO » clignotante, de la couleur du prioritaire, vers son trône ;</li>
 *   <li>compte à rebours de réapparition ;</li>
 *   <li>texte « FIGHT ! » pendant la première seconde.</li>
 * </ul>
 * Coordonnées dans un repère fixe de {@code width} x {@code height} (le viewport du HUD).
 */
public class Hud {
    private static final float BOX_WIDTH = 14f;
    private static final float BOX_HEIGHT = 8f;
    private static final float BOX_GAP = 4f;
    private static final float BORDER = 1f;
    private static final float INDICATOR_TOP_MARGIN = 10f;
    /** Largeur du repère « trône » aux deux extrémités de l'indicateur. */
    private static final float THRONE_WIDTH = 4f;

    private static final float ARROW_MARGIN = 14f;
    private static final float ARROW_SHAFT_LENGTH = 22f;
    private static final float ARROW_SHAFT_THICKNESS = 6f;
    private static final float ARROW_HEAD_LENGTH = 12f;
    private static final float ARROW_HEAD_HEIGHT = 18f;
    private static final float BLINK_PERIOD = 0.8f;
    private static final float BLINK_VISIBLE = 0.55f;

    /** Durée du fondu de sortie du texte « FIGHT ». */
    private static final float FIGHT_FADE = 0.25f;

    private final Fonts fonts;
    private final float width;
    private final float height;
    private final Color tmp = new Color();

    public Hud(Fonts fonts, float width, float height) {
        this.fonts = fonts;
        this.width = width;
        this.height = height;
    }

    /**
     * Dessine le HUD. Le batch et le ShapeRenderer doivent être fermés et déjà projetés dans le repère du HUD.
     *
     * @param fightTime temps écoulé depuis le début du match, pour le texte « FIGHT »
     */
    public void draw(SpriteBatch batch, ShapeRenderer shapes, Match match, float fightTime) {
        PlayerId priority = match.getPriority();
        // La phase neutre ne désigne aucun joueur : case centrale neutre et aucune flèche GO.
        Color priorityColor = priority == null ? Palette.TEXT_DIM : Palette.of(priority);
        boolean arrowVisible = priority != null && match.getElapsed() % BLINK_PERIOD < BLINK_VISIBLE;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawScreenIndicator(shapes, match.getCurrentScreen(), priorityColor);
        if (arrowVisible) {
            drawArrow(shapes, priority.getGoalDirection(), priorityColor);
        }
        shapes.end();

        batch.begin();
        drawIndicatorLabels(batch);
        if (arrowVisible) {
            drawArrowLabel(batch, priority);
        }
        drawRespawn(batch, match);
        drawFight(batch, fightTime);
        batch.end();
    }

    private float indicatorWidth() {
        return GameConfig.SCREEN_COUNT * BOX_WIDTH + (GameConfig.SCREEN_COUNT - 1) * BOX_GAP;
    }

    private float indicatorLeft() {
        return (width - indicatorWidth()) / 2f;
    }

    private float indicatorBottom() {
        return height - INDICATOR_TOP_MARGIN - BOX_HEIGHT;
    }

    /** Une case par écran, de -3 (à gauche) à +3 (à droite). */
    private void drawScreenIndicator(ShapeRenderer shapes, int currentScreen, Color priorityColor) {
        float left = indicatorLeft();
        float bottom = indicatorBottom();
        for (int i = 0; i < GameConfig.SCREEN_COUNT; i++) {
            int index = i - GameConfig.SCREENS_PER_SIDE;
            float x = left + i * (BOX_WIDTH + BOX_GAP);
            shapes.setColor(index == currentScreen ? Palette.SCREEN_BORDER : Palette.TEXT_DIM);
            shapes.rect(x, bottom, BOX_WIDTH, BOX_HEIGHT);
            shapes.setColor(index == currentScreen ? priorityColor : Palette.SCREEN_EMPTY);
            shapes.rect(x + BORDER, bottom + BORDER, BOX_WIDTH - 2 * BORDER, BOX_HEIGHT - 2 * BORDER);
        }
        // Trônes : J2 gagne tout à gauche, J1 tout à droite.
        float throneHeight = BOX_HEIGHT + 4f;
        shapes.setColor(Palette.of(PlayerId.P2));
        shapes.rect(left - BOX_GAP - THRONE_WIDTH, bottom - 2f, THRONE_WIDTH, throneHeight);
        shapes.setColor(Palette.of(PlayerId.P1));
        shapes.rect(left + indicatorWidth() + BOX_GAP, bottom - 2f, THRONE_WIDTH, throneHeight);
    }

    private void drawIndicatorLabels(SpriteBatch batch) {
        float textTop = indicatorBottom() + BOX_HEIGHT;
        float gap = BOX_GAP + THRONE_WIDTH + 6f;
        UiText.drawRight(batch, fonts.small(), "J2", Palette.of(PlayerId.P2), indicatorLeft() - gap, textTop);
        UiText.drawLeft(batch, fonts.small(), "J1", Palette.of(PlayerId.P1),
                indicatorLeft() + indicatorWidth() + gap, textTop);
    }

    /** Position verticale du centre de la flèche GO. */
    private float arrowCenterY() {
        return height * 0.68f;
    }

    /** Flèche collée au bord de l'écran, pointant vers le trône du prioritaire. */
    private void drawArrow(ShapeRenderer shapes, int direction, Color color) {
        float total = ARROW_SHAFT_LENGTH + ARROW_HEAD_LENGTH;
        float cy = arrowCenterY();
        // Pointe de la flèche, contre le bord vers lequel il faut courir.
        float tip = direction > 0 ? width - ARROW_MARGIN : ARROW_MARGIN;
        float headBase = tip - direction * ARROW_HEAD_LENGTH;
        float shaftEnd = tip - direction * total;

        shapes.setColor(color);
        shapes.rect(Math.min(shaftEnd, headBase), cy - ARROW_SHAFT_THICKNESS / 2f,
                ARROW_SHAFT_LENGTH, ARROW_SHAFT_THICKNESS);
        shapes.triangle(tip, cy,
                headBase, cy + ARROW_HEAD_HEIGHT / 2f,
                headBase, cy - ARROW_HEAD_HEIGHT / 2f);
    }

    private void drawArrowLabel(SpriteBatch batch, PlayerId priority) {
        int direction = priority.getGoalDirection();
        float total = ARROW_SHAFT_LENGTH + ARROW_HEAD_LENGTH;
        float tip = direction > 0 ? width - ARROW_MARGIN : ARROW_MARGIN;
        float arrowCenterX = tip - direction * total / 2f;
        Color color = Palette.of(priority);
        UiText.drawCentered(batch, fonts.medium(), "GO", color, arrowCenterX,
                arrowCenterY() + ARROW_HEAD_HEIGHT / 2f + 20f);
        UiText.drawCentered(batch, fonts.small(), "J" + priority.getNumber(), color, arrowCenterX,
                arrowCenterY() - ARROW_HEAD_HEIGHT / 2f - 6f);
    }

    private void drawRespawn(SpriteBatch batch, Match match) {
        PlayerId respawning = match.getRespawningPlayer();
        if (respawning == null) {
            return;
        }
        int seconds = (int) Math.ceil(match.getRespawnRemaining());
        String text = "J" + respawning.getNumber() + " REAPPARAIT DANS " + seconds;
        // Un délai expiré peut attendre un support libre : ne pas annoncer une réapparition impossible.
        if (match.isRespawnReady()) text = "J" + respawning.getNumber() + " ATTEND UNE POSITION LIBRE";
        UiText.drawCentered(batch, fonts.small(), text, Palette.of(respawning), width / 2f,
                indicatorBottom() - 8f);
    }

    private void drawFight(SpriteBatch batch, float fightTime) {
        float duration = GameConfig.FIGHT_BANNER_DURATION;
        if (fightTime >= duration) {
            return;
        }
        float alpha = Math.min(1f, (duration - fightTime) / FIGHT_FADE);
        tmp.set(Palette.HIGHLIGHT).a = alpha;
        float textTop = height / 2f + fonts.title().getCapHeight() / 2f;
        UiText.drawCentered(batch, fonts.title(), "FIGHT !", tmp, width / 2f, textTop);
    }
}
