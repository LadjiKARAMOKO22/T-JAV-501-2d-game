package com.thronerush.view.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.thronerush.config.GameConfig;
import com.thronerush.model.PlayerId;
import com.thronerush.rules.Match;
import com.thronerush.rules.RoundSeries;
import com.thronerush.view.loader.Fonts;

/**
 * HUD minimal du match, lu depuis {@link Match} :
 * <ul>
 *   <li>indicateur des 7 écrans en haut, l'écran courant rempli de la couleur du prioritaire ;</li>
 *   <li>flèche « GO » clignotante, de la couleur du prioritaire, vers son trône ;</li>
 *   <li>cases de score de la série à côté de « J1 » et « J2 », remplies par manche gagnée ;</li>
 *   <li>compte à rebours de réapparition ;</li>
 *   <li>texte « MANCHE N » puis « FIGHT ! » pendant la première seconde.</li>
 * </ul>
 * Coordonnées dans un repère fixe de {@code width} x {@code height} (le viewport du HUD).
 */
public class Hud {
    /** Largeur d'une case de l'indicateur d'écrans. */
    private static final float BOX_WIDTH = 14f;
    /** Hauteur d'une case de l'indicateur d'écrans. */
    private static final float BOX_HEIGHT = 8f;
    /** Écart entre deux cases de l'indicateur. */
    private static final float BOX_GAP = 4f;
    /** Épaisseur de la bordure des cases. */
    private static final float BORDER = 1f;
    /** Marge entre le haut du HUD et l'indicateur. */
    private static final float INDICATOR_TOP_MARGIN = 10f;
    /** Largeur du repère « trône » aux deux extrémités de l'indicateur. */
    private static final float THRONE_WIDTH = 4f;

    /** Marge entre la pointe de la flèche GO et le bord de l'écran. */
    private static final float ARROW_MARGIN = 14f;
    /** Longueur du corps de la flèche GO. */
    private static final float ARROW_SHAFT_LENGTH = 22f;
    /** Épaisseur du corps de la flèche GO. */
    private static final float ARROW_SHAFT_THICKNESS = 6f;
    /** Longueur de la pointe de la flèche GO. */
    private static final float ARROW_HEAD_LENGTH = 12f;
    /** Hauteur de la base de la pointe de la flèche GO. */
    private static final float ARROW_HEAD_HEIGHT = 18f;
    /** Période du clignotement de la flèche GO, en secondes. */
    private static final float BLINK_PERIOD = 0.8f;
    /** Durée visible de la flèche dans chaque période, en secondes. */
    private static final float BLINK_VISIBLE = 0.55f;

    /** Cases de score : une par manche à gagner, à côté du nom du joueur. */
    private static final float PIP_SIZE = 6f;
    /** Écart entre deux cases de score. */
    private static final float PIP_GAP = 3f;
    /** Largeur réservée au texte « J1 » ou « J2 » à côté de l'indicateur. */
    private static final float LABEL_WIDTH = 16f;

    /** Durée du fondu de sortie du texte « FIGHT ». */
    private static final float FIGHT_FADE = 0.25f;

    /** Polices du jeu. */
    private final Fonts fonts;
    /** Largeur du repère du HUD. */
    private final float width;
    /** Hauteur du repère du HUD. */
    private final float height;
    /** Couleur de travail réutilisée pour les fondus, sans allocation par image. */
    private final Color tmp = new Color();

    /**
     * Prépare le HUD pour un repère fixe.
     *
     * @param fonts polices du jeu
     * @param width largeur du repère du HUD
     * @param height hauteur du repère du HUD
     */
    public Hud(Fonts fonts, float width, float height) {
        this.fonts = fonts;
        this.width = width;
        this.height = height;
    }

    /**
     * Dessine le HUD. Le batch et le ShapeRenderer doivent être fermés et déjà projetés dans le repère du HUD.
     *
     * @param batch pinceau de sprites, fermé
     * @param shapes pinceau de formes, fermé
     * @param match manche en cours
     * @param series score de la série, pour les cases de score et le numéro de manche
     */
    public void draw(SpriteBatch batch, ShapeRenderer shapes, Match match, RoundSeries series) {
        PlayerId priority = match.getPriority();
        // La phase neutre ne désigne aucun joueur : case centrale neutre et aucune flèche GO.
        Color priorityColor = priority == null ? Palette.TEXT_DIM : Palette.of(priority);
        boolean arrowVisible = priority != null && match.getElapsed() % BLINK_PERIOD < BLINK_VISIBLE;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawScreenIndicator(shapes, match.getCurrentScreen(), priorityColor);
        if (series.getRounds() > 1) {
            drawRoundPips(shapes, series);
        }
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
        drawFight(batch, match.getElapsed(), series);
        batch.end();
    }

    /** {@return largeur totale des cases de l'indicateur d'écrans} */
    private float indicatorWidth() {
        return GameConfig.SCREEN_COUNT * BOX_WIDTH + (GameConfig.SCREEN_COUNT - 1) * BOX_GAP;
    }

    /** {@return bord gauche de l'indicateur, centré dans le HUD} */
    private float indicatorLeft() {
        return (width - indicatorWidth()) / 2f;
    }

    /** {@return bas des cases de l'indicateur} */
    private float indicatorBottom() {
        return height - INDICATOR_TOP_MARGIN - BOX_HEIGHT;
    }

    /**
     * Une case par écran, de -3 (à gauche) à +3 (à droite), plus le repère des deux trônes.
     *
     * @param shapes pinceau de formes, ouvert en mode Filled
     * @param currentScreen index de l'écran suivi par la caméra
     * @param priorityColor couleur de remplissage de l'écran courant
     */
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

    /** {@return écart entre l'indicateur et le texte « J1 » ou « J2 »} */
    private static float labelGap() {
        return BOX_GAP + THRONE_WIDTH + 6f;
    }

    /**
     * Écrit « J2 » à gauche et « J1 » à droite de l'indicateur, du côté de leur trône.
     *
     * @param batch pinceau de sprites, ouvert
     */
    private void drawIndicatorLabels(SpriteBatch batch) {
        float textTop = indicatorBottom() + BOX_HEIGHT;
        UiText.drawRight(batch, fonts.small(), "J2", Palette.of(PlayerId.P2), indicatorLeft() - labelGap(), textTop);
        UiText.drawLeft(batch, fonts.small(), "J1", Palette.of(PlayerId.P1),
                indicatorLeft() + indicatorWidth() + labelGap(), textTop);
    }

    /**
     * Une case par manche à gagner, au-delà du nom de chaque joueur, côté de son trône.
     * Les cases se remplissent depuis le nom vers l'extérieur.
     *
     * @param shapes pinceau de formes, ouvert en mode Filled
     * @param series score de la série
     */
    private void drawRoundPips(ShapeRenderer shapes, RoundSeries series) {
        float bottom = indicatorBottom() + (BOX_HEIGHT - PIP_SIZE) / 2f;
        float p1Start = indicatorLeft() + indicatorWidth() + labelGap() + LABEL_WIDTH + PIP_GAP * 2f;
        float p2Start = indicatorLeft() - labelGap() - LABEL_WIDTH - PIP_GAP * 2f - PIP_SIZE;
        for (int i = 0; i < series.winsNeeded(); i++) {
            float step = i * (PIP_SIZE + PIP_GAP);
            drawPip(shapes, p1Start + step, bottom, PlayerId.P1, i < series.getWins(PlayerId.P1));
            drawPip(shapes, p2Start - step, bottom, PlayerId.P2, i < series.getWins(PlayerId.P2));
        }
    }

    /**
     * Dessine une case de score.
     *
     * @param shapes pinceau de formes, ouvert en mode Filled
     * @param x bord gauche de la case
     * @param y bord bas de la case
     * @param player joueur à qui appartient la case
     * @param won {@code true} si la manche correspondante est gagnée : la case prend sa couleur
     */
    private void drawPip(ShapeRenderer shapes, float x, float y, PlayerId player, boolean won) {
        shapes.setColor(Palette.TEXT_DIM);
        shapes.rect(x, y, PIP_SIZE, PIP_SIZE);
        shapes.setColor(won ? Palette.of(player) : Palette.SCREEN_EMPTY);
        shapes.rect(x + BORDER, y + BORDER, PIP_SIZE - 2 * BORDER, PIP_SIZE - 2 * BORDER);
    }

    /** {@return position verticale du centre de la flèche GO} */
    private float arrowCenterY() {
        return height * 0.68f;
    }

    /**
     * Flèche collée au bord de l'écran, pointant vers le trône du prioritaire.
     *
     * @param shapes pinceau de formes, ouvert en mode Filled
     * @param direction +1 vers la droite, -1 vers la gauche
     * @param color couleur du prioritaire
     */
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

    /**
     * Écrit « GO » au-dessus de la flèche et le numéro du prioritaire en dessous.
     *
     * @param batch pinceau de sprites, ouvert
     * @param priority joueur qui a la priorité
     */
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

    /**
     * Annonce le compte à rebours de réapparition, ou l'attente d'une place libre.
     *
     * @param batch pinceau de sprites, ouvert
     * @param match manche en cours
     */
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

    /**
     * Affiche « FIGHT ! » (et le numéro de manche) au début du match, avec un fondu de sortie.
     *
     * @param batch pinceau de sprites, ouvert
     * @param fightTime secondes de jeu depuis le début de la manche
     * @param series série en cours, pour le numéro de manche
     */
    private void drawFight(SpriteBatch batch, float fightTime, RoundSeries series) {
        float duration = GameConfig.FIGHT_BANNER_DURATION;
        if (fightTime >= duration) {
            return;
        }
        float alpha = Math.min(1f, (duration - fightTime) / FIGHT_FADE);
        tmp.set(Palette.HIGHLIGHT).a = alpha;
        float textTop = height / 2f + fonts.title().getCapHeight() / 2f;
        UiText.drawCentered(batch, fonts.title(), "FIGHT !", tmp, width / 2f, textTop);
        if (series.getRounds() > 1) {
            tmp.set(Palette.TEXT).a = alpha;
            UiText.drawCentered(batch, fonts.medium(), "MANCHE " + series.getCurrentRound(), tmp,
                    width / 2f, textTop + 28f);
        }
    }
}
