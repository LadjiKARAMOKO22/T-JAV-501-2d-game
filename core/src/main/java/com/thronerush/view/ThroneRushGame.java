package com.thronerush.view;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.thronerush.rules.MatchSetup;
import com.thronerush.rules.RoundSeries;
import com.thronerush.view.audio.AudioSettings;
import com.thronerush.view.audio.AudioSettingsStore;
import com.thronerush.view.audio.MusicPlayer;
import com.thronerush.view.input.KeyBindings;
import com.thronerush.view.input.KeyBindingsStore;
import com.thronerush.view.loader.Fonts;
import com.thronerush.view.screen.ControlsScreen;
import com.thronerush.view.screen.CreditsScreen;
import com.thronerush.view.screen.FighterSelectScreen;
import com.thronerush.view.screen.GameScreen;
import com.thronerush.view.screen.MainMenuScreen;
import com.thronerush.view.screen.MapSelectScreen;
import com.thronerush.view.screen.RoundsSelectScreen;
import com.thronerush.view.screen.SettingsScreen;
import com.thronerush.view.screen.VictoryScreen;
import com.thronerush.view.ui.MenuBackground;

/**
 * {@link com.badlogic.gdx.ApplicationListener} partagé par toutes les plateformes.
 * Possède les ressources communes (batch, polices, fond des menus) et gère l'enchaînement des écrans :
 * <pre>
 * Menu principal ─┬─ Jouer ──► Manches ──► Classes ──► Map ──► Manche 1 ──(Échap)──► Pause ─┬─ Reprendre
 *                 │                                               │                       ├─ Recommencer ──► Manche 1
 *                 │                                               │                       └─ Retour au menu
 *                 │                                               └─ trône atteint ─┬─ série en cours ──► Manche suivante
 *                 │                                                                 └─ série gagnée ──► Victoire ─┬─ Rejouer
 *                 │                                                                                             ├─ Changer les réglages
 *                 │                                                                                             └─ Menu principal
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
    /** Manches, classes et map du prochain match, remplis par les écrans d'avant-match et gardés pour « Rejouer ». */
    private final MatchSetup setup = new MatchSetup();
    /** Score de la série en cours, créé à chaque nouveau match. */
    private RoundSeries series;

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

    /** Avant-match, étape 1 : nombre de manches. */
    public void chooseRounds() {
        changeScreen(new RoundsSelectScreen(this));
    }

    /** Avant-match, étape 2 : classe de chaque joueur. */
    public void chooseFighters() {
        changeScreen(new FighterSelectScreen(this));
    }

    /** Avant-match, étape 3 : map. */
    public void chooseMap() {
        changeScreen(new MapSelectScreen(this));
    }

    /** Lance un nouveau match avec les réglages actuels, score à zéro (« Jouer », « Recommencer », « Rejouer »). */
    public void startMatch() {
        series = new RoundSeries(setup.getRounds());
        playNextRound();
    }

    /** Lance la manche suivante de la série en cours. */
    public void playNextRound() {
        changeScreen(new GameScreen(this, setup, series));
    }

    /** @return les réglages du prochain match, modifiés par les écrans d'avant-match */
    public MatchSetup getSetup() {
        return setup;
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

    /** @param finished série terminée, qui désigne le vainqueur et le score final */
    public void showVictory(RoundSeries finished) {
        changeScreen(new VictoryScreen(this, finished));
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
