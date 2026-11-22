package com.thronerush.view.input;

import com.badlogic.gdx.Preferences;
import com.thronerush.model.PlayerId;

/**
 * Sauvegarde les touches dans les {@link Preferences} LibGDX (un fichier dans le dossier utilisateur).
 * Une entrée par touche, par exemple {@code P1.JUMP = 51}.
 */
public final class KeyBindingsStore {
    /** Fichier de préférences LibGDX où sont écrites les touches. */
    private final Preferences preferences;

    /**
     * Branche la sauvegarde sur un fichier de préférences.
     *
     * @param preferences fichier de préférences LibGDX, déjà ouvert
     */
    public KeyBindingsStore(Preferences preferences) {
        this.preferences = preferences;
    }

    /**
     * Les entrées absentes ou invalides gardent leur touche par défaut. On ne lit que les entrées présentes :
     * réappliquer une touche par défaut pourrait reprendre, par échange, une touche sauvegardée ailleurs.
     * Passer par {@link KeyBindings#bind} garantit l'absence de doublon même si le fichier a été modifié à la main.
     *
     * @return touches sauvegardées, complétées par les touches par défaut
     */
    public KeyBindings load() {
        KeyBindings bindings = KeyBindings.defaults();
        for (PlayerId player : PlayerId.values()) {
            for (Action action : Action.values()) {
                String entry = entry(player, action);
                if (!preferences.contains(entry)) {
                    continue;
                }
                int key = preferences.getInteger(entry);
                if (KeyBindings.isBindable(key)) {
                    bindings.bind(player, action, key);
                }
            }
        }
        return bindings;
    }

    /**
     * Écrit toutes les touches sur le disque.
     *
     * @param bindings touches à sauvegarder
     */
    public void save(KeyBindings bindings) {
        for (PlayerId player : PlayerId.values()) {
            for (Action action : Action.values()) {
                preferences.putInteger(entry(player, action), bindings.keyOf(player, action));
            }
        }
        preferences.flush(); // sans flush, rien n'est écrit sur le disque
    }

    /**
     * Clé d'une touche dans le fichier, par exemple {@code P1.JUMP}.
     *
     * @param player joueur concerné
     * @param action action concernée
     * @return nom de l'entrée de préférences
     */
    private static String entry(PlayerId player, Action action) {
        return player.name() + "." + action.name();
    }
}
