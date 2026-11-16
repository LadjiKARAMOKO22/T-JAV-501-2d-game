package com.thronerush.view;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.thronerush.config.Arena;
import com.thronerush.model.PlayerId;
import com.thronerush.view.audio.AudioSettings;
import com.thronerush.view.audio.AudioSettingsStore;
import com.thronerush.view.audio.MusicPlayer;
import com.thronerush.view.input.KeyBindings;
import com.thronerush.view.input.KeyBindingsStore;
import com.thronerush.view.loader.Fonts;
import com.thronerush.view.screen.ControlsScreen;
import com.thronerush.view.screen.CreditsScreen;
import com.thronerush.view.screen.GameScreen;
import com.thronerush.view.screen.MainMenuScreen;
import com.thronerush.view.screen.MapSelectScreen;
import com.thronerush.view.screen.SettingsScreen;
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
 *                 ├─ Paramètres ─► Retour (volume musique, volume effets, couper le son)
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
    /** Fichier de préférences LibGDX où sont sauvegardés les réglages du son. */
    private static final String AUDIO_PREFERENCES_NAME = "thronerush-audio";

    private SpriteBatch batch;
    private ShapeRenderer shapes;
    private Fonts fonts;
    private MenuBackground menuBackground;
    /** Musique de fond, partagée par tous les écrans pour ne pas couper entre deux menus. */
    private MusicPlayer music;
    private AudioSettingsStore audioSettingsStore;
    /** Unique jeu de réglages du son : lu par la musique et les effets, modifié par l'écran des paramètres. */
    private AudioSettings audioSettings;
    private KeyBindingsStore keyBindingsStore;
    /** Unique table des touches : lue par les contrôleurs en partie, modifiée par l'écran des contrôles. */
    private KeyBindings keyBindings;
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
        audioSettingsStore = new AudioSettingsStore(Gdx.app.getPreferences(AUDIO_PREFERENCES_NAME));
        audioSettings = audioSettingsStore.load();
        music = new MusicPlayer(audioSettings);
        keyBindingsStore = new KeyBindingsStore(Gdx.app.getPreferences(PREFERENCES_NAME));
        keyBindings = keyBindingsStore.load();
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
        super.render();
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

    public void showSettings() {
        changeScreen(new SettingsScreen(this));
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

    public MusicPlayer getMusic() {
        return music;
    }

    public AudioSettings getAudioSettings() {
        return audioSettings;
    }

    /** Applique les réglages du son tout de suite et les écrit sur le disque. */
    public void saveAudioSettings() {
        music.applyVolume();
        audioSettingsStore.save(audioSettings);
    }

    public KeyBindings getKeyBindings() {
        return keyBindings;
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
        music.dispose();
        fonts.dispose();
        shapes.dispose();
        batch.dispose();
    }
}
