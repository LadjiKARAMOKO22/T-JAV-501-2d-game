package com.thronerush.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.thronerush.model.Arena;
import com.thronerush.model.AttackHeight;
import com.thronerush.model.Box;
import com.thronerush.model.Fighter;
import com.thronerush.model.Knight;
import com.thronerush.model.PlayerId;
import com.thronerush.model.Spearman;

/** L'arbitre ne connaît que des Fighter : la portée du lancier vient uniquement de ses stats. */
class SpearmanReachTest {
    private static final Box FLOOR = new Box(0f, 0f, 4480f, 48f);
    private static final Arena ARENA = new Arena(List.of(FLOOR), List.of());

    /**
     * Défenseur immobile en 2255 : sa hurtbox va de 2245 à 2265.
     * Les lames du chevalier s'arrêtent au plus à 2244, celles du lancier vont au moins jusqu'à 2258.
     */
    @Test void everyAttackHitsWhereTheKnightMisses() {
        for (AttackHeight height : AttackHeight.values()) {
            assertEquals(CombatResult.Type.NONE,
                    attackAt55Pixels(new Knight(2200f, 48f, true, ARENA), height).type(), "chevalier " + height);

            CombatResult result = attackAt55Pixels(new Spearman(2200f, 48f, true, ARENA), height);
            assertEquals(CombatResult.Type.HIT, result.type(), "lancier " + height);
            assertEquals(PlayerId.P1, result.attacker());
        }
    }

    /**
     * Chaque attaquant est observé au milieu de sa première image active, à son propre tempo.
     * Le temps avance par pas de 1/60 s comme en jeu : un seul grand pas ferait traverser le sol par gravité.
     */
    private static CombatResult attackAt55Pixels(Fighter attacker, AttackHeight height) {
        Fighter defender = new Knight(2255f, 48f, false, ARENA);
        attacker.attack(height);
        float remaining = (height.getPreparationFrames() + 0.5f) * attacker.getStats().attackFrameDuration();
        while (remaining > 0f) {
            float step = Math.min(remaining, 1f / 60f);
            attacker.update(step);
            remaining -= step;
        }
        return new CombatResolver().resolve(attacker, defender);
    }
}
