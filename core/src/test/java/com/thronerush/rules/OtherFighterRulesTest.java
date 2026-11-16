package com.thronerush.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.thronerush.model.Arena;
import com.thronerush.model.AttackHeight;
import com.thronerush.model.Box;
import com.thronerush.model.Fighter;
import com.thronerush.model.Knight;
import com.thronerush.model.PlayerId;
import com.thronerush.model.TestFighter;

/** Les règles acceptent n'importe quel Fighter : la portée vient des stats, pas d'un test de type. */
class OtherFighterRulesTest {
    private static final float WIDTH = 4480f;
    private static final Box FLOOR = new Box(0f, 0f, WIDTH, 48f);
    private static final Arena ARENA = new Arena(List.of(FLOOR), List.of());

    /** Même placement : le chevalier n'atteint pas sa cible, la lame deux fois plus longue la touche. */
    @Test void longerReachHitsWhereTheKnightMisses() {
        assertEquals(CombatResult.Type.NONE, midAttackAt70Pixels(new Knight(2200f, 48f, true, ARENA)).type());

        CombatResult result = midAttackAt70Pixels(new TestFighter(2200f, 48f, true, ARENA));
        assertEquals(CombatResult.Type.HIT, result.type());
        assertEquals(PlayerId.P1, result.attacker());
    }

    @Test void matchGameplayKillsAndRespawnsAgainstAnotherFighter() {
        Fighter spear = new TestFighter(2200f, 48f, true, ARENA);
        Fighter knight = new Knight(2270f, 48f, false, ARENA);
        Match match = new Match();
        MatchGameplay gameplay = new MatchGameplay(match, spear, knight, List.of(FLOOR), List.of(), WIDTH);
        spear.attack(AttackHeight.MID);
        spear.update(1.5f * Knight.STATS.attackFrameDuration());

        assertTrue(gameplay.handleCombat(new CombatResolver().resolve(spear, knight)));
        assertTrue(knight.isDead());
        assertEquals(PlayerId.P1, match.getPriority());
        gameplay.update(1f);
        assertFalse(knight.isDead());
        assertEquals(RespawnPolicy.respawnX(match.getCurrentScreen(), PlayerId.P1, knight), knight.getX());
    }

    /** Le défenseur, un chevalier immobile, a sa hurtbox de 2260 à 2280. */
    private static CombatResult midAttackAt70Pixels(Fighter attacker) {
        Fighter defender = new Knight(2270f, 48f, false, ARENA);
        attacker.attack(AttackHeight.MID);
        attacker.update(1.5f * Knight.STATS.attackFrameDuration());
        return new CombatResolver().resolve(attacker, defender);
    }
}
