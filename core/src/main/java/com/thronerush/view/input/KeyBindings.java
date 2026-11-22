package com.thronerush.view.input;

import java.util.EnumMap;
import java.util.Map;

import com.badlogic.gdx.Input.Keys;
import com.thronerush.model.PlayerId;

/**
 * Touches des deux joueurs, qui partagent le même clavier.
 * Invariant : une touche ne sert qu'à une seule action, tous joueurs confondus.
 * Les contrôleurs lisent cette table à chaque image : une modification s'applique tout de suite.
 */
public final class KeyBindings {
    /** Touche de chaque action, pour chaque joueur (codes LibGDX). */
    private final Map<PlayerId, EnumMap<Action, Integer>> keys = new EnumMap<>(PlayerId.class);

    /** Crée une table aux touches par défaut ; passer par {@link #defaults()}. */
    private KeyBindings() {
        for (PlayerId player : PlayerId.values()) {
            keys.put(player, new EnumMap<>(Action.class));
        }
        resetToDefaults();
    }

    /** {@return une table remplie avec les touches par défaut} */
    public static KeyBindings defaults() {
        return new KeyBindings();
    }

    /**
     * Échap ouvre la pause et F1 affiche les boîtes de debug : elles restent réservées.
     *
     * @param key code de touche LibGDX
     * @return {@code true} si la touche existe et n'est pas réservée
     */
    public static boolean isBindable(int key) {
        return key > Keys.UNKNOWN && key <= Keys.MAX_KEYCODE && key != Keys.ESCAPE && key != Keys.F1;
    }

    /**
     * Donne la touche actuelle d'une action.
     *
     * @param player joueur concerné
     * @param action action recherchée
     * @return code de touche LibGDX
     */
    public int keyOf(PlayerId player, Action action) {
        return keys.get(player).get(action);
    }

    /**
     * Associe {@code key} à l'action. Si la touche servait déjà ailleurs, cette autre action
     * récupère l'ancienne touche (échange) : on ne crée jamais de doublon.
     *
     * @param player joueur concerné
     * @param action action à modifier
     * @param key nouvelle touche (code LibGDX)
     * @throws IllegalArgumentException si la touche est réservée ou invalide
     */
    public void bind(PlayerId player, Action action, int key) {
        if (!isBindable(key)) {
            throw new IllegalArgumentException("touche non assignable : " + key);
        }
        int previous = keyOf(player, action);
        for (EnumMap<Action, Integer> playerKeys : keys.values()) {
            playerKeys.replaceAll((other, otherKey) -> otherKey == key ? previous : otherKey);
        }
        keys.get(player).put(action, key);
    }

    /** Rend à chaque action des deux joueurs sa touche d'origine. */
    public void resetToDefaults() {
        keys.forEach((player, playerKeys) -> {
            for (Action action : Action.values()) {
                playerKeys.put(action, action.defaultKey(player));
            }
        });
    }
}
