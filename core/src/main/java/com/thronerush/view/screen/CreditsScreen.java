package com.thronerush.view.screen;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.ui.MenuList;
import com.thronerush.view.ui.Palette;
import com.thronerush.view.ui.UiText;

/** Crédits des ressources utilisées par le jeu, sur deux colonnes : le jeu à gauche, les sons à droite. */
public class CreditsScreen extends MenuScreen {
    /** {rôle, auteur} */
    private static final String[][] GAME_CREDITS = {
        {"CHEVALIER", "AAMATNIEKS"},
        {"CHATEAU", "SZADI ART"},
        {"CARTE", "TILED"},
        {"POLICE", "PRESS START 2P - CODEMAN38 (OFL)"},
        {"MOTEUR", "LIBGDX"},
    };
    /** {rôle, auteur (site)} ; le détail des fichiers et licences est dans le README. */
    private static final String[][] SOUND_CREDITS = {
        {"THEME DU MENU", "MATTHEW PABLO (OPENGAMEART)"},
        {"THEMES DE COMBAT", "THOR ARISLAND - GEMINI"},
        {"FANFARE DE VICTOIRE", "EMAND_EDROFF (PIXABAY)"},
        {"EPEES (FREESOUND)", "XXCHR0NOSXX - QVANTOR - EMINYILDIRIM"},
        {"COUP QUI TOUCHE", "PIXABAY"},
        {"PAS", "KENNEY (CC0)"},
    };
    /** Centre de la colonne de gauche (jeu). */
    private static final float LEFT_COLUMN_X = CENTER_X - WIDTH / 4f;
    /** Centre de la colonne de droite (sons). */
    private static final float RIGHT_COLUMN_X = CENTER_X + WIDTH / 4f;
    /** Haut des titres de colonne. */
    private static final float HEADER_TOP = HEIGHT - 88f;
    /** Haut du premier crédit de chaque colonne. */
    private static final float FIRST_LINE_TOP = HEADER_TOP - 22f;
    /** Écart vertical entre deux crédits. */
    private static final float LINE_HEIGHT = 30f;

    /**
     * Prépare l'écran des crédits.
     *
     * @param game jeu, qui fournit les ressources partagées et les changements d'écran
     */
    public CreditsScreen(ThroneRushGame game) {
        super(game, "CREDITS");
    }

    @Override
    protected MenuList createMenu() {
        return new MenuList(fonts.medium(), CENTER_X, 52f, 32f)
                .add("RETOUR", game::showMainMenu);
    }

    @Override
    protected void drawContent(SpriteBatch batch, float time) {
        drawColumn(batch, "JEU", GAME_CREDITS, LEFT_COLUMN_X);
        drawColumn(batch, "SONS", SOUND_CREDITS, RIGHT_COLUMN_X);
    }

    /**
     * Écrit une colonne de crédits : un rôle en gris, son auteur dessous.
     *
     * @param batch pinceau de sprites, ouvert
     * @param header titre de la colonne
     * @param credits paires {rôle, auteur}
     * @param centerX centre horizontal de la colonne
     */
    private void drawColumn(SpriteBatch batch, String header, String[][] credits, float centerX) {
        UiText.drawCentered(batch, fonts.small(), header, Palette.HIGHLIGHT, centerX, HEADER_TOP);
        float y = FIRST_LINE_TOP;
        for (String[] credit : credits) {
            UiText.drawCentered(batch, fonts.small(), credit[0], Palette.TEXT_DIM, centerX, y);
            UiText.drawCentered(batch, fonts.small(), credit[1], Palette.TEXT, centerX, y - 12f);
            y -= LINE_HEIGHT;
        }
    }
}
