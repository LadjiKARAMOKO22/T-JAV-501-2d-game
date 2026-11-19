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
    private static final int NO_KEY = Keys.UNKNOWN;
    private static final float ACTION_COLUMN_RIGHT = 230f;
    private static final float P1_COLUMN_X = 340f;
    private static final float P2_COLUMN_X = 480f;
    private static final float HEADER_TOP = HEIGHT - 84f;
    private static final float FIRST_ROW_TOP = HEADER_TOP - 24f;
    private static final float ROW_SPACING = 20f;
    private static final float HINT_TOP = FIRST_ROW_TOP - Action.values().length * ROW_SPACING - 8f;
    private static final float FOOTER_TOP = HINT_TOP - 32f;

    private final KeyBindings bindings;
    private MenuList menu;

    /** Case en attente d'une touche ; {@code null} hors saisie. */
    private PlayerId capturePlayer;
    private Action captureAction;
    /** Touche reçue par {@link #keyCatcher}, traitée à l'image suivante dans {@link #interceptInput()}. */
    private int capturedKey = NO_KEY;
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
        // Les touches ne s'assignent qu'au clavier : B sur la manette annule comme Échap.
        if (key == Keys.ESCAPE || game.getMenuInput().back()) {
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

    @Override
    public void hide() {
        stopCapture(); // ne jamais laisser notre InputProcessor actif après avoir quitté l'écran
        super.hide();
    }

    private void startCapture(PlayerId player, Action action) {
        capturePlayer = player;
        captureAction = action;
        capturedKey = NO_KEY;
        menu.setLabel(cellIndex(player, action), "...");
        previousProcessor = Gdx.input.getInputProcessor();
        Gdx.input.setInputProcessor(keyCatcher);
    }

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

    private void resetToDefaults() {
        bindings.resetToDefaults();
        game.saveKeyBindings();
        refreshLabels();
    }

    private void refreshLabels() {
        for (PlayerId player : PlayerId.values()) {
            for (Action action : Action.values()) {
                menu.setLabel(cellIndex(player, action), keyName(player, action));
            }
        }
    }

    private String keyName(PlayerId player, Action action) {
        return KeyNames.of(bindings.keyOf(player, action));
    }

    /** Index de la case dans le menu, selon l'ordre d'ajout de {@link #createMenu()}. */
    private static int cellIndex(PlayerId player, Action action) {
        return player.ordinal() * Action.values().length + action.ordinal();
    }

    private static float columnX(PlayerId player) {
        return player.select(P1_COLUMN_X, P2_COLUMN_X);
    }

    private static float rowTop(Action action) {
        return FIRST_ROW_TOP - action.ordinal() * ROW_SPACING;
    }
}
