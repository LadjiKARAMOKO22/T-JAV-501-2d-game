package com.thronerush.view.input;

/**
 * Un périphérique vu sous l'angle des actions de jeu : le reste du code ne sait pas
 * s'il s'agit d'une touche, d'un bouton ou d'un stick.
 */
public interface ActionSource {
    /** @return true tant que l'action est maintenue */
    boolean isHeld(Action action);

    /** @return true uniquement à l'image où l'action commence */
    boolean isPressed(Action action);

    /**
     * Combine plusieurs périphériques au niveau des actions (et non des commandes) :
     * un joueur au clavier et à la manette produit une seule commande de déplacement par image.
     */
    static ActionSource anyOf(ActionSource... sources) {
        ActionSource[] copy = sources.clone();
        return new ActionSource() {
            @Override
            public boolean isHeld(Action action) {
                for (ActionSource source : copy) {
                    if (source.isHeld(action)) return true;
                }
                return false;
            }

            @Override
            public boolean isPressed(Action action) {
                for (ActionSource source : copy) {
                    if (source.isPressed(action)) return true;
                }
                return false;
            }
        };
    }
}
