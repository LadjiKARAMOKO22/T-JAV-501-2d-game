package com.thronerush.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.thronerush.model.PlayerId;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.input.Action;
import com.thronerush.view.input.KeyBindings;
import com.thronerush.view.ui.KeyNames;
import com.thronerush.view.ui.MenuList;
import com.thronerush.view.ui.Palette;
import com.thronerush.view.ui.UiText;

/**
 * Tableau des touches des deux joueurs, modifiables : valider une case puis appuyer sur la nouvelle touche.
 * Une touche déjà prise est échangée avec l'action qui l'utilisait. Chaque changement est sauvegardé aussitôt.
 */
public class ControlsScreen extends MenuScreen {
    /** Valeur de {@link #capturedKey} quand aucune touche n'a été reçue. */
    private static final int NO_KEY = Keys.UNKNOWN;
    /** Bord droit de la colonne des noms d'action. */
    private static final float ACTION_COLUMN_RIGHT = 230f;
    /** Centre de la colonne des touches de J1. */
    private static final float P1_COLUMN_X = 340f;
    /** Centre de la colonne des touches de J2. */
    private static final float P2_COLUMN_X = 480f;
    /** Haut des titres de colonne « JOUEUR 1 » et « JOUEUR 2 ». */
    private static final float HEADER_TOP = HEIGHT - 84f;
    /** Haut de la première ligne d'action. */
    private static final float FIRST_ROW_TOP = HEADER_TOP - 24f;
    /** Écart vertical entre deux lignes d'action. */
    private static final float ROW_SPACING = 20f;
    /** Haut de l'aide affichée sous le tableau. */
    private static final float HINT_TOP = FIRST_ROW_TOP - Action.values().length * ROW_SPACING - 8f;
    /** Haut de l'entrée « PAR DEFAUT ». */
    private static final float FOOTER_TOP = HINT_TOP - 32f;

    /** Table des touches, partagée avec le jeu. */
    private final KeyBindings bindings;
    /** Cases du tableau puis entrées du pied de page, dans l'ordre de navigation. */
    private MenuList menu;

    /** Case en attente d'une touche ; {@code null} hors saisie. */
    private PlayerId capturePlayer;
    /** Action en attente d'une touche ; {@code null} hors saisie. */
    private Action captureAction;
    /** Touche reçue par {@link #keyCatcher}, traitée à l'image suivante dans {@link #interceptInput()}. */
    private int capturedKey = NO_KEY;
    /** Gestionnaire d'entrées actif avant la saisie, rétabli à sa fin. */
    private InputProcessor previousProcessor;

    /**
     * La touche est mémorisée ici puis appliquée pendant render(). L'appliquer tout de suite laisserait
     * isKeyJustPressed la voir dans la même image : Échap quitterait l'écran, Entrée relancerait une saisie.
     */
    private final InputProcessor keyCatcher = new InputAdapter() {
        @Override
        public boolean keyDown(int keycode) {
            capturedKey = keycode;
            return true;
        }
    };

    /**
     * Prépare l'écran des contrôles.
     *
     * @param game jeu, qui fournit la table des touches et les changements d'écran
     */
    public ControlsScreen(ThroneRushGame game) {
        super(game, "CONTROLES");
        this.bindings = game.getKeyBindings();
    }

    @Override
    protected MenuList createMenu() {
        menu = new MenuList(fonts.small(), CENTER_X, FOOTER_TOP, ROW_SPACING);
        // Ordre d'ajout = ordre de navigation : la colonne de J1, puis celle de J2, puis le pied de page.
        for (PlayerId player : PlayerId.values()) {
            for (Action action : Action.values()) {
                menu.add(keyName(player, action), columnX(player), rowTop(action),
                        () -> startCapture(player, action));
            }
        }
        menu.add("PAR DEFAUT", CENTER_X, FOOTER_TOP, this::resetToDefaults);
        menu.add("RETOUR", CENTER_X, FOOTER_TOP - ROW_SPACING, game::showMainMenu);
        return menu;
    }

    @Override
    protected boolean interceptInput() {
        if (captureAction == null) {
            return false;
        }
        int key = capturedKey;
        capturedKey = NO_KEY;
        if (key == Keys.ESCAPE) {
            stopCapture();
        } else if (KeyBindings.isBindable(key)) {
            bindings.bind(capturePlayer, captureAction, key);
            game.saveKeyBindings();
            stopCapture();
        }
        // Aucune touche, ou une touche réservée (F1) : on reste en attente.
        return true;
    }

    @Override
    protected void drawContent(SpriteBatch batch, float time) {
        for (PlayerId player : PlayerId.values()) {
            UiText.drawCentered(batch, fonts.small(), "JOUEUR " + player.getNumber(),
                    Palette.of(player), columnX(player), HEADER_TOP);
        }
        for (Action action : Action.values()) {
            UiText.drawRight(batch, fonts.small(), action.label(), Palette.TEXT, ACTION_COLUMN_RIGHT, rowTop(action));
        }
        String hint = captureAction == null
                ? "S'ACCROUPIR + ATTAQUE : ATTAQUE BASSE"
                : "APPUIE SUR UNE TOUCHE  (ECHAP : ANNULER)";
        UiText.drawCentered(batch, fonts.small(), hint, Palette.TEXT_DIM, CENTER_X, HINT_TOP);
    }

    /** Termine une saisie éventuelle avant de quitter l'écran. */
    @Override
    public void hide() {
        stopCapture(); // ne jamais laisser notre InputProcessor actif après avoir quitté l'écran
        super.hide();
    }

    /**
     * Met une case en attente de touche et détourne le clavier vers {@link #keyCatcher}.
     *
     * @param player joueur de la case
     * @param action action de la case
     */
    private void startCapture(PlayerId player, Action action) {
        capturePlayer = player;
        captureAction = action;
        capturedKey = NO_KEY;
        menu.setLabel(cellIndex(player, action), "...");
        previousProcessor = Gdx.input.getInputProcessor();
        Gdx.input.setInputProcessor(keyCatcher);
    }

    /** Termine la saisie en cours, rend le clavier au menu et rafraîchit les cases. */
    private void stopCapture() {
        if (captureAction == null) {
            return;
        }
        Gdx.input.setInputProcessor(previousProcessor);
        previousProcessor = null;
        capturePlayer = null;
        captureAction = null;
        refreshLabels(); // un échange a pu modifier une autre case
    }

    /** Rend leurs touches d'origine aux deux joueurs et sauvegarde. */
    private void resetToDefaults() {
        bindings.resetToDefaults();
        game.saveKeyBindings();
        refreshLabels();
    }

    /** Réécrit le nom de touche de chaque case. */
    private void refreshLabels() {
        for (PlayerId player : PlayerId.values()) {
            for (Action action : Action.values()) {
                menu.setLabel(cellIndex(player, action), keyName(player, action));
            }
        }
    }

    /**
     * Nom affiché de la touche d'une action.
     *
     * @param player joueur concerné
     * @param action action concernée
     * @return nom AZERTY de la touche
     */
    private String keyName(PlayerId player, Action action) {
        return KeyNames.of(bindings.keyOf(player, action));
    }

    /**
     * Index de la case dans le menu, selon l'ordre d'ajout de {@link #createMenu()}.
     *
     * @param player joueur de la case
     * @param action action de la case
     * @return index de l'entrée dans le menu
     */
    private static int cellIndex(PlayerId player, Action action) {
        return player.ordinal() * Action.values().length + action.ordinal();
    }

    /**
     * Centre de la colonne d'un joueur.
     *
     * @param player joueur concerné
     * @return abscisse du centre de sa colonne
     */
    private static float columnX(PlayerId player) {
        return player.select(P1_COLUMN_X, P2_COLUMN_X);
    }

    /**
     * Haut de la ligne d'une action.
     *
     * @param action action concernée
     * @return ordonnée du haut de sa ligne
     */
    private static float rowTop(Action action) {
        return FIRST_ROW_TOP - action.ordinal() * ROW_SPACING;
    }
}
