package com.thronerush.model;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Caractéristiques propres à un personnage : ses vitesses et ses boîtes. Java pur, sans LibGDX.
 * Deux personnages qui ne diffèrent que par des nombres (portée, vitesse) partagent donc le même code.
 * Les boîtes sont locales : ancrées au centre horizontal des pieds, orientées vers la droite,
 * puis placées dans le monde par {@link Box#at}. La gravité et le nombre d'images de chaque coup
 * ({@link AttackHeight}) restent communs ; seul le tempo des coups change d'un personnage à l'autre.
 *
 * @param runSpeed vitesse de course, en pixels de map par seconde
 * @param jumpSpeed vitesse verticale au décollage, en pixels de map par seconde
 * @param rollSpeed vitesse de roulé-boulé, en pixels de map par seconde
 * @param rollDuration durée d'un roulé-boulé, en secondes
 * @param attackFrameDuration durée d'une image d'attaque, en secondes : plus elle est longue, plus le coup est lent
 * @param attackCooldown délai après la fin d'un coup (fini ou paré) avant d'en relancer un, en secondes ; 0 = aucun
 * @param standingBox corps debout : hurtbox debout ET corps physique contre le décor
 * @param loweredBox hurtbox accroupie ou en roulade
 * @param attackFrames pour chaque hauteur, une boîte de lame par image active, dans l'ordre
 */
public record FighterStats(float runSpeed, float jumpSpeed, float rollSpeed, float rollDuration,
                           float attackFrameDuration, float attackCooldown, Box standingBox, Box loweredBox,
                           Map<AttackHeight, List<Box>> attackFrames) {

    /** Refuse des stats incomplètes et rend la table des lames non modifiable. */
    public FighterStats {
        if (!(attackFrameDuration > 0f) || Float.isInfinite(attackFrameDuration)) {
            throw new IllegalArgumentException("durée d'image d'attaque strictement positive et finie requise");
        }
        if (!(attackCooldown >= 0f) || Float.isInfinite(attackCooldown)) {
            throw new IllegalArgumentException("temps de recharge positif ou nul et fini requis");
        }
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
