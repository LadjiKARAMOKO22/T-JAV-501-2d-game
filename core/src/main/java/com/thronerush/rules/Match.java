package com.thronerush.rules;

import com.thronerush.config.GameConfig;
import com.thronerush.model.PlayerId;

/**
 * État d'un match : qui a la priorité, sur quel écran on se trouve, qui réapparaît et qui a gagné.
 * C'est la source de vérité lue par le HUD. Java pur, sans LibGDX.
 */
public class Match {
    private PlayerId priority;
    private int currentScreen;
    private PlayerId respawningPlayer;
    private float respawnTimer;
    private PlayerId winner;
    private float elapsed;

    /** @param initialPriority joueur qui a la priorité au coup d'envoi */
    public Match(PlayerId initialPriority) {
        if (initialPriority == null) {
            throw new IllegalArgumentException("la priorité initiale ne peut pas être null");
        }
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

    /** Fait avancer les minuteurs du match. Ne fait rien une fois le match terminé. */
    public void update(float delta) {
        if (isOver()) {
            return;
        }
        elapsed += delta;
        if (respawningPlayer != null) {
            respawnTimer -= delta;
            if (respawnTimer <= 0f) {
                respawnTimer = 0f;
                respawningPlayer = null;
            }
        }
    }

    /**
     * Un joueur meurt (chute dans un trou, plus tard un coup d'épée) : l'adversaire prend la priorité.
     * Pas de délai : le mort réapparaît dans la même image (voir {@link Referee}).
     *
     * @return false si le match est déjà terminé
     */
    public boolean kill(PlayerId victim) {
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
     *         Un recul vers un écran déjà traversé renvoie false.
     */
    public boolean followPriority(float priorityKnightX) {
        if (isOver()) {
            return false;
        }
        int previous = currentScreen;
        currentScreen = screenIndexAt(priorityKnightX);
        return (currentScreen - previous) * priority.getGoalDirection() > 0;
    }

    /** Donne la priorité à un joueur (par exemple après avoir tué l'adversaire). */
    public void givePriority(PlayerId player) {
        if (player == null) {
            throw new IllegalArgumentException("player ne peut pas être null");
        }
        if (!isOver()) {
            priority = player;
        }
    }

    /** Lance le compte à rebours de réapparition d'un joueur tué. */
    public void startRespawn(PlayerId player, float delay) {
        if (player == null || delay < 0f) {
            throw new IllegalArgumentException("joueur null ou délai négatif");
        }
        respawningPlayer = player;
        respawnTimer = delay;
    }

    /**
     * Un joueur atteint sa zone de victoire. Il ne gagne que s'il a la priorité.
     *
     * @return true si cette arrivée termine le match
     */
    public boolean reachGoal(PlayerId player) {
        if (isOver() || player != priority) {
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
