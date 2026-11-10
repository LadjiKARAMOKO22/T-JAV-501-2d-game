package com.thronerush.model;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Caractéristiques propres à un personnage : ses vitesses et ses boîtes. Java pur, sans LibGDX.
 * Deux personnages qui ne diffèrent que par des nombres (portée, vitesse) partagent donc le même code.
 * Les boîtes sont locales : ancrées au centre horizontal des pieds, orientées vers la droite,
 * puis placées dans le monde par {@link Box#at}. La gravité et les timings d'attaque restent communs.
 *
 * @param runSpeed vitesse de course, en pixels de map par seconde
 * @param jumpSpeed vitesse verticale au décollage, en pixels de map par seconde
 * @param rollSpeed vitesse de roulé-boulé, en pixels de map par seconde
 * @param rollDuration durée d'un roulé-boulé, en secondes
 * @param standingBox corps debout : hurtbox debout ET corps physique contre le décor
 * @param loweredBox hurtbox accroupie ou en roulade
 * @param attackFrames pour chaque hauteur, une boîte de lame par image active, dans l'ordre
 */
public record FighterStats(float runSpeed, float jumpSpeed, float rollSpeed, float rollDuration,
                           Box standingBox, Box loweredBox, Map<AttackHeight, List<Box>> attackFrames) {

    /** Refuse des stats incomplètes et rend la table des lames non modifiable. */
    public FighterStats {
        if (standingBox == null || loweredBox == null || attackFrames == null) {
            throw new IllegalArgumentException("boîtes du personnage obligatoires");
        }
        Map<AttackHeight, List<Box>> copy = new EnumMap<>(AttackHeight.class);
        for (AttackHeight height : AttackHeight.values()) {
            List<Box> frames = attackFrames.get(height);
            if (frames == null || frames.isEmpty()) {
                throw new IllegalArgumentException("au moins une boîte de lame requise pour " + height);
            }
            copy.put(height, List.copyOf(frames));
        }
        attackFrames = Collections.unmodifiableMap(copy);
    }
}
