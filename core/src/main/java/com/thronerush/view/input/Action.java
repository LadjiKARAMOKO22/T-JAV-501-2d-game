package com.thronerush.view.input;

import com.badlogic.gdx.Input.Keys;
import com.thronerush.model.PlayerId;

/**
 * Action qu'un joueur peut associer à une touche, avec ses touches par défaut et son bouton de manette.
 * L'attaque basse n'a pas de touche : c'est l'attaque moyenne donnée pendant l'accroupissement.
 */
public enum Action {
    LEFT("GAUCHE", Keys.A, Keys.LEFT, PadInput.LEFT),
    RIGHT("DROITE", Keys.D, Keys.RIGHT, PadInput.RIGHT),
    CROUCH("S'ACCROUPIR", Keys.S, Keys.DOWN, PadInput.DOWN),
    ROLL("ROULADE", Keys.J, Keys.L, PadInput.B),
    JUMP("SAUT", Keys.W, Keys.UP, PadInput.A),
    ATTACK_MID("ATTAQUE", Keys.F, Keys.SPACE, PadInput.X),
    ATTACK_HIGH("ATTAQUE HAUTE", Keys.R, Keys.P, PadInput.Y);

    private final String label;
    private final int defaultP1;
    private final int defaultP2;
    private final PadInput padInput;

    /** Les codes LibGDX suivent la position QWERTY : {@code Keys.A} est la touche Q d'un clavier AZERTY. */
    Action(String label, int defaultP1, int defaultP2, PadInput padInput) {
        this.label = label;
        this.defaultP1 = defaultP1;
        this.defaultP2 = defaultP2;
        this.padInput = padInput;
    }

    /** @return l'entrée de manette de cette action, la même pour les deux joueurs */
    public PadInput padInput() {
        return padInput;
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
