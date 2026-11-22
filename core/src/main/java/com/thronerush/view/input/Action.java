package com.thronerush.view.input;

import com.badlogic.gdx.Input.Keys;
import com.thronerush.model.PlayerId;

/**
 * Action qu'un joueur peut associer à une touche, avec ses touches par défaut.
 * L'attaque basse n'a pas de touche : c'est l'attaque moyenne donnée pendant l'accroupissement.
 */
public enum Action {
    /** Courir vers la gauche. */
    LEFT("GAUCHE", Keys.A, Keys.LEFT),
    /** Courir vers la droite. */
    RIGHT("DROITE", Keys.D, Keys.RIGHT),
    /** Garde basse, tant que la touche est maintenue ; avec l'attaque, donne l'attaque basse. */
    CROUCH("S'ACCROUPIR", Keys.S, Keys.DOWN),
    /** Roulade dans le sens du regard. */
    ROLL("ROULADE", Keys.J, Keys.L),
    /** Saut. */
    JUMP("SAUT", Keys.W, Keys.UP),
    /** Attaque moyenne, ou basse pendant l'accroupissement. */
    ATTACK_MID("ATTAQUE", Keys.F, Keys.SPACE),
    /** Attaque haute ; prime sur l'attaque moyenne si les deux sont pressées. */
    ATTACK_HIGH("ATTAQUE HAUTE", Keys.R, Keys.P);

    /** Nom affiché dans l'écran des contrôles. */
    private final String label;
    /** Touche par défaut de J1 (code LibGDX). */
    private final int defaultP1;
    /** Touche par défaut de J2 (code LibGDX). */
    private final int defaultP2;

    /**
     * Les codes LibGDX suivent la position QWERTY : {@code Keys.A} est la touche Q d'un clavier AZERTY.
     *
     * @param label nom affiché dans l'écran des contrôles
     * @param defaultP1 touche par défaut de J1
     * @param defaultP2 touche par défaut de J2
     */
    Action(String label, int defaultP1, int defaultP2) {
        this.label = label;
        this.defaultP1 = defaultP1;
        this.defaultP2 = defaultP2;
    }

    /** {@return le nom affiché dans l'écran des contrôles} */
    public String label() {
        return label;
    }

    /**
     * Touche d'origine de cette action, rétablie par la remise à zéro des contrôles.
     *
     * @param player joueur concerné
     * @return la touche d'origine de cette action pour ce joueur (code LibGDX)
     */
    public int defaultKey(PlayerId player) {
        return player.select(defaultP1, defaultP2);
    }
}
