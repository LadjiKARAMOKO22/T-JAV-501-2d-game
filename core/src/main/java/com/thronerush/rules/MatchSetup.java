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
    public static final int DEFAULT_ROUNDS = 3;

    private final Map<PlayerId, FighterClass> fighters = new EnumMap<>(PlayerId.class);
    private int rounds = DEFAULT_ROUNDS;
    private MapChoice map = MapChoice.CHATEAU;

    /** Réglages par défaut : 3 manches, chevalier contre lancier, au château. */
    public MatchSetup() {
        fighters.put(PlayerId.P1, FighterClass.KNIGHT);
        fighters.put(PlayerId.P2, FighterClass.SPEARMAN);
    }

    public int getRounds() {
        return rounds;
    }

    /** @param rounds une des valeurs de {@link #ROUND_OPTIONS} */
    public void setRounds(int rounds) {
        if (!ROUND_OPTIONS.contains(rounds)) {
            throw new IllegalArgumentException("nombre de manches non proposé : " + rounds);
        }
        this.rounds = rounds;
    }

    public FighterClass getFighter(PlayerId player) {
        return fighters.get(player);
    }

    public void setFighter(PlayerId player, FighterClass fighterClass) {
        if (player == null || fighterClass == null) {
            throw new IllegalArgumentException("joueur et classe obligatoires");
        }
        fighters.put(player, fighterClass);
    }

    public MapChoice getMap() {
        return map;
    }

    public void setMap(MapChoice map) {
        if (map == null) {
            throw new IllegalArgumentException("map obligatoire");
        }
        this.map = map;
    }
}
