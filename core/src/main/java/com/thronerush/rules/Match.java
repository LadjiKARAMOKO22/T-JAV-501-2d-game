package com.thronerush.rules;

import com.thronerush.config.GameConfig;
import com.thronerush.model.PlayerId;

/**
 * État d'un match : qui a la priorité, sur quel écran on se trouve, qui réapparaît et qui a gagné.
 * C'est la source de vérité lue par le HUD. Java pur, sans LibGDX.
 * Hors du paquet {@code rules}, il est en lecture seule : seules les règles le modifient.
 */
public class Match {
    private PlayerId priority;
    private int currentScreen;
    private PlayerId respawningPlayer;
    private float respawnTimer;
    private PlayerId winner;
    private float elapsed;
    /** Séries indépendantes, indexées par l'identité du joueur et conservées à la réapparition. */
    private final int[] consecutiveDeaths = new int[PlayerId.values().length];

    /** Commence le duel central sans priorité ; le premier kill ouvre la progression. */
    public Match() { this(null); }

    /** @param initialPriority joueur prioritaire, ou null pour le duel initial neutre */
    public Match(PlayerId initialPriority) {
        this.priority = initialPriority;
    }

    /**
     * Index de l'écran qui contient une abscisse de la map, borné à [-3, +3].
     * L'écran 0 commence à {@code SCREENS_PER_SIDE * SCREEN_WIDTH}.
     */
    public static int screenIndexAt(float x) {
        int index = (int) Math.floor(x / GameConfig.SCREEN_WIDTH) - GameConfig.SCREENS_PER_SIDE;
        return Math.max(-GameConfig.SCREENS_PER_SIDE, Math.min(GameConfig.SCREENS_PER_SIDE, index));
    }

    /** Abscisse du centre d'un écran, dans la map. */
    public static float screenCenterX(int index) {
        return (index + GameConfig.SCREENS_PER_SIDE + 0.5f) * GameConfig.SCREEN_WIDTH;
    }

    /** Abscisse du bord gauche d'un écran, dans la map. */
    public static float screenLeftX(int index) {
        return screenCenterX(index) - GameConfig.SCREEN_WIDTH / 2f;
    }

    /** Fait avancer les minuteurs du match. Ne fait rien une fois le match terminé. */
    void update(float delta) {
        if (isOver()) {
            return;
        }
        elapsed += delta;
        if (respawningPlayer != null) {
            respawnTimer = Math.max(0f, respawnTimer - delta);
            // Le joueur reste en attente à zéro jusqu'à la confirmation d'un placement sûr.
            if (respawnTimer < 0.000001f) respawnTimer = 0f;
        }
    }

    /**
     * Un joueur meurt en tombant dans un trou : l'adversaire prend la priorité.
     * Pas de délai : le mort réapparaît dans la même image (voir {@link DeathRules#handleFalls}).
     * Un coup d'épée passe, lui, par {@link #registerKill} et son délai de réapparition.
     *
     * @return false si le match est déjà terminé
     */
    boolean kill(PlayerId victim) {
        if (victim == null) {
            throw new IllegalArgumentException("victim ne peut pas être null");
        }
        if (isOver()) {
            return false;
        }
        givePriority(victim.opponent());
        return true;
    }

    /**
     * La caméra suit le joueur prioritaire : on passe sur l'écran où il se trouve.
     *
     * @return true si le prioritaire vient d'entrer dans un écran plus proche de son trône.
     *         Un recul vers un écran déjà traversé renvoie false, tout comme l'absence de priorité
     *         (duel central avant le premier kill : la caméra reste sur l'écran 0).
     */
    boolean followPriority(float leaderX) {
        if (isOver() || priority == null) {
            return false;
        }
        int previous = currentScreen;
        currentScreen = screenIndexAt(leaderX);
        return (currentScreen - previous) * priority.getGoalDirection() > 0;
    }

    /** Donne la priorité à un joueur (par exemple après avoir tué l'adversaire). */
    void givePriority(PlayerId player) {
        if (player == null) {
            throw new IllegalArgumentException("player ne peut pas être null");
        }
        if (!isOver()) {
            priority = player;
        }
    }

    /** Lance le compte à rebours de réapparition d'un joueur tué. */
    void startRespawn(PlayerId player, float delay) {
        if (player == null || !Float.isFinite(delay) || delay < 0f) {
            throw new IllegalArgumentException("joueur null ou délai négatif");
        }
        respawningPlayer = player;
        respawnTimer = delay;
    }

    /**
     * Enregistre un kill déjà validé par le combat et donne la priorité à son auteur.
     * Une attente existante interdit de compter à nouveau le même décès.
     * @param killer joueur vivant qui vient de toucher
     * @param victim adversaire tué
     * @return true si le kill a été enregistré, false après victoire ou pendant une attente
     */
    boolean registerKill(PlayerId killer, PlayerId victim) {
        if (killer == null || victim != killer.opponent()) {
            throw new IllegalArgumentException("le kill doit concerner deux adversaires");
        }
        if (isOver() || respawningPlayer != null) return false;
        consecutiveDeaths[victim.ordinal()]++;
        consecutiveDeaths[killer.ordinal()] = 0;
        givePriority(killer);
        startRespawn(victim, respawnDelayFor(consecutiveDeaths[victim.ordinal()]));
        return true;
    }

    /**
     * @param deaths nombre de décès consécutifs, au moins un
     * @return délai GDD : 1 ; 1,5 ; 2 ; 2,5 ; puis 3 secondes au maximum
     */
    public static float respawnDelayFor(int deaths) {
        if (deaths < 1) throw new IllegalArgumentException("au moins un décès requis");
        return Math.min(GameConfig.RESPAWN_DELAY, GameConfig.RESPAWN_INITIAL_DELAY
                + (deaths - 1) * GameConfig.RESPAWN_DELAY_INCREMENT);
    }

    /**
     * @param player joueur interrogé
     * @return série persistante de ses décès consécutifs
     */
    public int getConsecutiveDeaths(PlayerId player) { return consecutiveDeaths[player.ordinal()]; }

    /** @return true quand une réapparition attend uniquement son placement effectif. */
    public boolean isRespawnReady() { return respawningPlayer != null && respawnTimer == 0f; }

    /**
     * Acquitte une réapparition : l'expiration seule ne doit pas perdre l'identité du joueur mort.
     * @param player joueur effectivement replacé ; aucun effet s'il ne correspond pas à l'attente
     */
    void completeRespawn(PlayerId player) {
        if (isRespawnReady() && player == respawningPlayer) respawningPlayer = null;
    }

    /**
     * Un joueur atteint sa zone de victoire. Il ne gagne que s'il a la priorité.
     *
     * @return true si cette arrivée termine le match
     */
    boolean reachGoal(PlayerId player) {
        if (isOver() || player == null || player != priority) {
            return false;
        }
        winner = player;
        return true;
    }

    public PlayerId getPriority() {
        return priority;
    }

    public int getCurrentScreen() {
        return currentScreen;
    }

    /** @return le joueur en attente de réapparition, ou null */
    public PlayerId getRespawningPlayer() {
        return respawningPlayer;
    }

    /** @return secondes restantes avant la réapparition, 0 si personne n'attend */
    public float getRespawnRemaining() {
        return respawnTimer;
    }

    /** @return le gagnant, ou null si le match continue */
    public PlayerId getWinner() {
        return winner;
    }

    public boolean isOver() {
        return winner != null;
    }

    /** @return temps de jeu écoulé depuis le début du match, pauses exclues */
    public float getElapsed() {
        return elapsed;
    }
}
