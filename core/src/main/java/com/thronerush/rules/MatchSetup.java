package com.thronerush.rules;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.thronerush.config.MapChoice;
import com.thronerush.model.FighterClass;
import com.thronerush.model.PlayerId;

/**
 * Réglages choisis avant le match : nombre de manches, classe de chaque joueur et map.
 * Remplis étape par étape par les écrans d'avant-match, puis lus au lancement de chaque manche.
 * Java pur, sans LibGDX.
 */
public final class MatchSetup {
    /** Nombres de manches proposés ; toujours impairs pour qu'une série ne finisse jamais à égalité. */
    public static final List<Integer> ROUND_OPTIONS = List.of(1, 3, 5);
    /** Nombre de manches choisi tant que le joueur ne l'a pas changé. */
    public static final int DEFAULT_ROUNDS = 3;

    /** Classe choisie par chaque joueur. */
    private final Map<PlayerId, FighterClass> fighters = new EnumMap<>(PlayerId.class);
    /** Nombre de manches de la série, une valeur de {@link #ROUND_OPTIONS}. */
    private int rounds = DEFAULT_ROUNDS;
    /** Map choisie pour toutes les manches. */
    private MapChoice map = MapChoice.CHATEAU;

    /** Réglages par défaut : 3 manches, chevalier contre lancier, au château. */
    public MatchSetup() {
        fighters.put(PlayerId.P1, FighterClass.KNIGHT);
        fighters.put(PlayerId.P2, FighterClass.SPEARMAN);
    }

    /** {@return nombre de manches de la série} */
    public int getRounds() {
        return rounds;
    }

    /**
     * Choisit le nombre de manches de la série.
     *
     * @param rounds une des valeurs de {@link #ROUND_OPTIONS}
     * @throws IllegalArgumentException si la valeur n'est pas proposée
     */
    public void setRounds(int rounds) {
        if (!ROUND_OPTIONS.contains(rounds)) {
            throw new IllegalArgumentException("nombre de manches non proposé : " + rounds);
        }
        this.rounds = rounds;
    }

    /**
     * Donne la classe choisie par un joueur.
     *
     * @param player joueur interrogé
     * @return sa classe de combattant
     */
    public FighterClass getFighter(PlayerId player) {
        return fighters.get(player);
    }

    /**
     * Choisit la classe d'un joueur.
     *
     * @param player joueur concerné
     * @param fighterClass classe choisie
     * @throws IllegalArgumentException si un argument vaut {@code null}
     */
    public void setFighter(PlayerId player, FighterClass fighterClass) {
        if (player == null || fighterClass == null) {
            throw new IllegalArgumentException("joueur et classe obligatoires");
        }
        fighters.put(player, fighterClass);
    }

    /** {@return map choisie pour toutes les manches} */
    public MapChoice getMap() {
        return map;
    }

    /**
     * Choisit la map de toutes les manches.
     *
     * @param map map choisie
     * @throws IllegalArgumentException si {@code map} vaut {@code null}
     */
    public void setMap(MapChoice map) {
        if (map == null) {
            throw new IllegalArgumentException("map obligatoire");
        }
        this.map = map;
    }
}
