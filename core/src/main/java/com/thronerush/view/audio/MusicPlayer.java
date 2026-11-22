package com.thronerush.view.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;

/**
 * Musique de fond du jeu. Une seule piste joue à la fois et elle survit aux changements d'écran :
 * passer du menu principal aux crédits ne relance pas le thème du menu.
 * <ul>
 *   <li>menus : « Woodland Fantasy » en boucle ;</li>
 *   <li>match : les deux thèmes de combat s'enchaînent à tour de rôle ;</li>
 *   <li>victoire : la fanfare une fois, puis retour au thème du menu.</li>
 * </ul>
 * Les pistes sont lues en streaming ({@link Music}) : seules quelques secondes sont en mémoire.
 */
public class MusicPlayer {
    /** Thème des menus, joué en boucle. */
    private static final String MENU_THEME = "music/theme/Woodland Fantasy.mp3";
    /** Thèmes de combat, enchaînés à tour de rôle pendant le match. */
    private static final String[] BATTLE_THEMES = {
            "music/theme/battle_theme_regular.mp3",
            "music/theme/Iron_March_of_Kings.mp3",
    };
    /** Fanfare de victoire, jouée une fois. */
    private static final String VICTORY_FANFARE =
            "music/sounds_effects/emand_edroff-victory-bell-success-fanfare-576275.mp3";

    /** Volume de base du menu et des thèmes de combat. */
    private static final float MUSIC_VOLUME = 0.5f;
    /** Volume de base de la fanfare. */
    private static final float FANFARE_VOLUME = 0.8f;

    /** Piste demandée en dernier. */
    private enum Mode {
        /** Aucune musique lancée. */
        NONE,
        /** Thème des menus. */
        MENU,
        /** Thèmes de combat. */
        MATCH,
        /** Fanfare de victoire. */
        VICTORY
    }

    /** Réglages du joueur ; relus par {@link #applyVolume()}. */
    private final AudioSettings settings;
    /** Thème des menus. */
    private final Music menu;
    /** Thèmes de combat, dans l'ordre de {@link #BATTLE_THEMES}. */
    private final Music[] battle;
    /** Fanfare de victoire. */
    private final Music victory;

    /** Piste demandée en dernier. */
    private Mode mode = Mode.NONE;
    /** Piste en cours de lecture, ou {@code null} avant la première. */
    private Music current;
    /** Index du thème de combat en cours ; le suivant prend le relais quand il se termine. */
    private int battleIndex;
    /** Le menu a été demandé pendant la fanfare : il démarrera quand elle sera finie. */
    private boolean menuAfterVictory;

    /**
     * Charge toutes les pistes en streaming et applique le volume.
     *
     * @param settings réglages du joueur ; relus par {@link #applyVolume()} après chaque changement
     */
    public MusicPlayer(AudioSettings settings) {
        this.settings = settings;
        menu = load(MENU_THEME);
        menu.setLooping(true);

        battle = new Music[BATTLE_THEMES.length];
        for (int i = 0; i < battle.length; i++) {
            battle[i] = load(BATTLE_THEMES[i]);
            // Pas de boucle : à la fin d'un thème, on passe au suivant.
            battle[i].setOnCompletionListener(finished -> nextBattleTheme());
        }

        victory = load(VICTORY_FANFARE);
        victory.setOnCompletionListener(finished -> {
            if (menuAfterVictory) {
                menuAfterVictory = false;
                switchTo(Mode.MENU, menu);
            }
        });
        applyVolume();
    }

    /**
     * Applique le volume musique des réglages à toutes les pistes, y compris celle en cours :
     * le changement s'entend tout de suite. Volume final = volume de base de la piste × réglage du joueur.
     */
    public void applyVolume() {
        float level = settings.musicVolume();
        menu.setVolume(MUSIC_VOLUME * level);
        for (Music music : battle) music.setVolume(MUSIC_VOLUME * level);
        victory.setVolume(FANFARE_VOLUME * level);
    }

    /**
     * Ouvre une piste en streaming.
     *
     * @param path chemin du fichier, relatif au dossier assets
     * @return piste prête à jouer
     */
    private static Music load(String path) {
        return Gdx.audio.newMusic(Gdx.files.internal(path));
    }

    /** Thème des menus. Sans effet s'il joue déjà ; attend la fin de la fanfare si elle joue. */
    public void playMenu() {
        if (mode == Mode.MENU) return;
        if (mode == Mode.VICTORY && victory.isPlaying()) {
            menuAfterVictory = true;
            return;
        }
        switchTo(Mode.MENU, menu);
    }

    /** Thème de combat, repris au début à chaque nouveau match (y compris « Recommencer »). */
    public void playMatch() {
        menuAfterVictory = false;
        battleIndex = 0;
        switchTo(Mode.MATCH, battle[battleIndex]);
    }

    /** Fanfare de victoire, jouée une seule fois. */
    public void playVictory() {
        if (mode == Mode.VICTORY) return;
        menuAfterVictory = false;
        switchTo(Mode.VICTORY, victory);
    }

    /** Enchaîne le thème de combat suivant quand le précédent se termine, seulement pendant un match. */
    private void nextBattleTheme() {
        if (mode != Mode.MATCH) return;
        battleIndex = (battleIndex + 1) % battle.length;
        current = battle[battleIndex];
        current.play();
    }

    /**
     * Arrête la piste en cours et lance la suivante.
     *
     * @param next nouveau mode
     * @param track piste à lancer
     */
    private void switchTo(Mode next, Music track) {
        if (current != null) current.stop();
        mode = next;
        current = track;
        current.play();
    }

    /** Libère toutes les pistes. */
    public void dispose() {
        menu.dispose();
        for (Music music : battle) music.dispose();
        victory.dispose();
    }
}
