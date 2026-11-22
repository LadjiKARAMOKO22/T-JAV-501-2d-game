package com.thronerush.view.screen;

import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.thronerush.model.PlayerId;
import com.thronerush.rules.MatchSetup;
import com.thronerush.rules.RoundSeries;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.ui.MenuList;
import com.thronerush.view.ui.Palette;
import com.thronerush.view.ui.UiText;

/**
 * Avant-match, étape 1 : nombre de manches (1, 3 ou 5).
 * Sous la liste, un aperçu des cases de score du HUD montre combien de manches il faut gagner.
 * <ul>
 *   <li>Haut/Bas, ou Z/S : choisir ; Entrée ou clic : valider et passer aux classes</li>
 *   <li>Échap : retour au menu principal</li>
 * </ul>
 */
public class RoundsSelectScreen extends MenuScreen {
    /** Nombres de manches proposés. */
    private static final List<Integer> OPTIONS = MatchSetup.ROUND_OPTIONS;

    /** Haut de la première option. */
    private static final float OPTIONS_TOP = 250f;
    /** Écart vertical entre deux options. */
    private static final float OPTIONS_SPACING = 34f;
    /** Bas des cases de score de l'aperçu. */
    private static final float PIPS_Y = 128f;
    /** Côté d'une case de score. */
    private static final float PIP_SIZE = 10f;
    /** Écart entre deux cases de score. */
    private static final float PIP_GAP = 6f;
    /** Écart entre le centre de l'écran et la première case de chaque joueur, place du « VS ». */
    private static final float PIPS_CENTER_GAP = 30f;

    /** Réglages du prochain match, partagés avec le jeu. */
    private final MatchSetup setup;
    /** Options et entrée « Retour », pour lire l'option sous le curseur. */
    private MenuList menu;

    /**
     * Prépare l'écran du choix du nombre de manches.
     *
     * @param game jeu, qui fournit les réglages du match et les changements d'écran
     */
    public RoundsSelectScreen(ThroneRushGame game) {
        super(game, "EN COMBIEN DE MANCHES ?");
        this.setup = game.getSetup();
    }

    @Override
    protected MenuList createMenu() {
        menu = new MenuList(fonts.medium(), CENTER_X, OPTIONS_TOP, OPTIONS_SPACING);
        for (int rounds : OPTIONS) {
            menu.add(rounds + (rounds > 1 ? " MANCHES" : " MANCHE"), () -> choose(rounds));
        }
        menu.add("RETOUR", CENTER_X, 64f, game::showMainMenu);
        menu.setSelected(OPTIONS.indexOf(setup.getRounds()));
        return menu;
    }

    /**
     * Enregistre le nombre de manches et passe au choix des classes.
     *
     * @param rounds nombre de manches choisi
     */
    private void choose(int rounds) {
        setup.setRounds(rounds);
        game.chooseFighters();
    }

    /** {@return le nombre de manches sous le curseur, ou le réglage actuel si le curseur est sur « Retour »} */
    private int highlightedRounds() {
        int selected = menu.getSelected();
        return selected < OPTIONS.size() ? OPTIONS.get(selected) : setup.getRounds();
    }

    @Override
    protected void drawUnderlay(float delta) {
        int wins = RoundSeries.winsNeeded(highlightedRounds());
        ShapeRenderer shapes = game.getShapes();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < wins; i++) {
            float offset = PIPS_CENTER_GAP + i * (PIP_SIZE + PIP_GAP);
            drawPip(shapes, CENTER_X - offset - PIP_SIZE, Palette.of(PlayerId.P1));
            drawPip(shapes, CENTER_X + offset, Palette.of(PlayerId.P2));
        }
        shapes.end();
    }

    /**
     * Une case de score, au même style que celles du HUD.
     *
     * @param shapes pinceau de formes, ouvert en mode Filled
     * @param x bord gauche de la case
     * @param color couleur du joueur
     */
    private void drawPip(ShapeRenderer shapes, float x, Color color) {
        shapes.setColor(Palette.TEXT_DIM);
        shapes.rect(x, PIPS_Y, PIP_SIZE, PIP_SIZE);
        shapes.setColor(color);
        shapes.rect(x + 1f, PIPS_Y + 1f, PIP_SIZE - 2f, PIP_SIZE - 2f);
    }

    @Override
    protected void drawContent(SpriteBatch batch, float time) {
        int rounds = highlightedRounds();
        int wins = RoundSeries.winsNeeded(rounds);
        float pipsTextTop = PIPS_Y + PIP_SIZE / 2f + 4f;
        float pipsWidth = wins * PIP_SIZE + (wins - 1) * PIP_GAP;
        UiText.drawCentered(batch, fonts.small(), "VS", Palette.TEXT_DIM, CENTER_X, pipsTextTop);
        UiText.drawRight(batch, fonts.small(), "J1", Palette.of(PlayerId.P1),
                CENTER_X - PIPS_CENTER_GAP - pipsWidth - 8f, pipsTextTop);
        UiText.drawLeft(batch, fonts.small(), "J2", Palette.of(PlayerId.P2),
                CENTER_X + PIPS_CENTER_GAP + pipsWidth + 8f, pipsTextTop);

        String rule = rounds == 1
                ? "MORT SUBITE : LE PREMIER SUR LE TRONE GAGNE"
                : "LE PREMIER A " + wins + " MANCHES GAGNEES L'EMPORTE";
        UiText.drawCentered(batch, fonts.small(), rule, Palette.TEXT, CENTER_X, PIPS_Y - 14f);

        UiText.drawCentered(batch, fonts.small(), "HAUT / BAS : CHOISIR     ENTREE : VALIDER     ECHAP : RETOUR",
                Palette.TEXT_DIM, CENTER_X, 20f);
    }
}
