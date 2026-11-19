package com.thronerush.view;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.thronerush.config.Arena;
import com.thronerush.model.PlayerId;
import com.thronerush.view.input.Gamepads;
import com.thronerush.view.input.KeyBindings;
import com.thronerush.view.input.KeyBindingsStore;
import com.thronerush.view.input.MenuInput;
import com.thronerush.view.loader.Fonts;
import com.thronerush.view.screen.ControlsScreen;
import com.thronerush.view.screen.CreditsScreen;
import com.thronerush.view.screen.GameScreen;
import com.thronerush.view.screen.MainMenuScreen;
import com.thronerush.view.screen.MapSelectScreen;
import com.thronerush.view.screen.VictoryScreen;
import com.thronerush.view.ui.MenuBackground;

/**
 * {@link com.badlogic.gdx.ApplicationListener} partagé par toutes les plateformes.
 * Possède les ressources communes (batch, polices, fond des menus) et gère l'enchaînement des écrans :
 * <pre>
 * Menu principal ─┬─ Jouer ──► Choix de la map ──► Partie ──(Échap)──► Pause ─┬─ Reprendre
 *                 │                                  │                        ├─ Recommencer ──► Partie
 *                 │                                  │                        └─ Retour au menu
 *                 │                                  └─ trône atteint ──► Victoire ─┬─ Rejouer ──► Partie
 *                 │                                                                  └─ Menu principal
 *                 ├─ Contrôles ──► Retour
 *                 ├─ Crédits ────► Retour
 *                 └─ Quitter
 * </pre>
 */
public class ThroneRushGame extends Game {
    /** Taille du repère des menus et du HUD : la même que la vue du jeu (un écran de l'arène). */
    public static final float UI_WIDTH = 640f;
    public static final float UI_HEIGHT = 368f;
    /** Fichier de préférences LibGDX où sont sauvegardées les touches. */
    private static final String PREFERENCES_NAME = "thronerush-controls";

    private SpriteBatch batch;
    private ShapeRenderer shapes;
    private Fonts fonts;
    private MenuBackground menuBackground;
    private KeyBindingsStore keyBindingsStore;
    /** Unique table des touches : lue par les contrôleurs en partie, modifiée par l'écran des contrôles. */
    private KeyBindings keyBindings;
    /** Manettes branchées, photographiées une fois par image pour tous les écrans. */
    private Gamepads gamepads;
    /** Navigation des menus, au clavier et à la manette. */
    private MenuInput menuInput;
    /** Écran à afficher au début de la prochaine image. */
    private Screen pendingScreen;
    /** Map du prochain match, choisie dans l'écran de choix de map. */
    private Arena arena = Arena.CHATEAU;

    @Override
    public void create() {
        batch = new SpriteBatch();
        shapes = new ShapeRenderer();
        fonts = new Fonts();
        menuBackground = new MenuBackground();
        keyBindingsStore = new KeyBindingsStore(Gdx.app.getPreferences(PREFERENCES_NAME));
        keyBindings = keyBindingsStore.load();
        gamepads = new Gamepads();
        menuInput = new MenuInput(gamepads);
        // DEBUG-PAD (temporaire)
        com.badlogic.gdx.controllers.Controllers.addListener(new com.badlogic.gdx.controllers.ControllerAdapter() {
            @Override public void connected(com.badlogic.gdx.controllers.Controller c) { Gdx.app.log("PAD", "connected " + c.getName()); }
            @Override public boolean buttonDown(com.badlogic.gdx.controllers.Controller c, int b) { Gdx.app.log("PAD", "button " + b + " A=" + c.getMapping().buttonA); return false; }
        });
        for (com.badlogic.gdx.controllers.Controller c : com.badlogic.gdx.controllers.Controllers.getControllers()) {
            Gdx.app.log("PAD", "at start: " + c.getName() + " connected=" + c.isConnected());
        }
        Gdx.app.log("PAD", "count=" + com.badlogic.gdx.controllers.Controllers.getControllers().size);
        setScreen(new MainMenuScreen(this));
    }

    @Override
    public void render() {
        // Le changement d'écran est différé : l'écran courant libère ses ressources dans hide(),
        // ce qui ne doit pas arriver au milieu de son propre render().
        if (pendingScreen != null) {
            Screen next = pendingScreen;
            pendingScreen = null;
            setScreen(next);
        }
        // Avant l'écran : tous les lecteurs de l'image voient la même photo des manettes.
        gamepads.update();
        debugRawPad(); // DEBUG-PAD (temporaire)
        super.render();
    }

    // DEBUG-PAD (temporaire) : valeurs brutes, sans mapping ni code du jeu.
    private String debugLastRaw = "";
    private float debugClock;
    private void debugRawPad() {
        debugClock += Gdx.graphics.getDeltaTime();
        StringBuilder raw = new StringBuilder();
        for (com.badlogic.gdx.controllers.Controller c : com.badlogic.gdx.controllers.Controllers.getControllers()) {
            raw.append(c.getName()).append(" buttons=[");
            for (int b = c.getMinButtonIndex(); b <= c.getMaxButtonIndex(); b++) if (c.getButton(b)) raw.append(b).append(' ');
            raw.append("] axes=[");
            for (int a = 0; a < c.getAxisCount(); a++) raw.append(String.format("%.1f ", c.getAxis(a)));
            raw.append("] ");
        }
        String now = raw.toString();
        if (!now.equals(debugLastRaw) || debugClock > 5f) {
            Gdx.app.log("RAW", now + (debugClock > 5f ? " (heartbeat)" : ""));
            debugLastRaw = now;
            debugClock = 0f;
        }
    }

    /** Demande l'affichage d'un écran au début de la prochaine image. */
    public void changeScreen(Screen screen) {
        pendingScreen = screen;
    }

    public void showMainMenu() {
        changeScreen(new MainMenuScreen(this));
    }

    /** Ouvre l'écran de choix de la map. */
    public void chooseMap() {
        changeScreen(new MapSelectScreen(this));
    }

    /** Lance un match sur la map choisie et la retient pour « Recommencer » et « Rejouer ». */
    public void startMatch(Arena chosen) {
        if (chosen == null) {
            throw new IllegalArgumentException("map obligatoire");
        }
        arena = chosen;
        startMatch();
    }

    /** Relance un match sur la dernière map choisie (« Recommencer » et « Rejouer »). */
    public void startMatch() {
        changeScreen(new GameScreen(this, arena));
    }

    /** @return la dernière map choisie (le château par défaut) */
    public Arena getArena() {
        return arena;
    }

    public void showControls() {
        changeScreen(new ControlsScreen(this));
    }

    public void showCredits() {
        changeScreen(new CreditsScreen(this));
    }

    public void showVictory(PlayerId winner) {
        changeScreen(new VictoryScreen(this, winner));
    }

    public void quit() {
        Gdx.app.exit();
    }

    public SpriteBatch getBatch() {
        return batch;
    }

    public ShapeRenderer getShapes() {
        return shapes;
    }

    public Fonts getFonts() {
        return fonts;
    }

    public MenuBackground getMenuBackground() {
        return menuBackground;
    }

    public KeyBindings getKeyBindings() {
        return keyBindings;
    }

    public Gamepads getGamepads() {
        return gamepads;
    }

    public MenuInput getMenuInput() {
        return menuInput;
    }

    /** Écrit les touches actuelles sur le disque. */
    public void saveKeyBindings() {
        keyBindingsStore.save(keyBindings);
    }

    @Override
    public void dispose() {
        super.dispose(); // appelle hide() sur l'écran courant, qui libère ses propres ressources
        if (pendingScreen != null) {
            pendingScreen.dispose();
            pendingScreen = null;
        }
        menuBackground.dispose();
        fonts.dispose();
        shapes.dispose();
        batch.dispose();
    }
}
