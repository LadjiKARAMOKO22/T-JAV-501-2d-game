package com.thronerush.view.input;

import com.badlogic.gdx.Input.Keys;
import com.thronerush.model.PlayerId;

/**
 * Action qu'un joueur peut associer à une touche, avec ses touches par défaut.
 * L'attaque basse n'a pas de touche : c'est l'attaque moyenne donnée pendant l'accroupissement.
 */
public enum Action {
    LEFT("GAUCHE", Keys.A, Keys.LEFT),
    RIGHT("DROITE", Keys.D, Keys.RIGHT),
    CROUCH("S'ACCROUPIR", Keys.S, Keys.DOWN),
    ROLL("ROULADE", Keys.J, Keys.L),
    JUMP("SAUT", Keys.W, Keys.UP),
    ATTACK_MID("ATTAQUE", Keys.F, Keys.SPACE),
    ATTACK_HIGH("ATTAQUE HAUTE", Keys.R, Keys.P);

    private final String label;
    private final int defaultP1;
    private final int defaultP2;

    /** Les codes LibGDX suivent la position QWERTY : {@code Keys.A} est la touche Q d'un clavier AZERTY. */
    Action(String label, int defaultP1, int defaultP2) {
        this.label = label;
        this.defaultP1 = defaultP1;
        this.defaultP2 = defaultP2;
    }

    /** @return le nom affiché dans l'écran des contrôles */
    public String label() {
        return label;
    }

    /** @return la touche d'origine de cette action pour ce joueur */
    public int defaultKey(PlayerId player) {
        return player.select(defaultP1, defaultP2);
    }
}
