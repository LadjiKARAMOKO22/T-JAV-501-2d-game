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
import com.thronerush.model.FighterClass;
import com.thronerush.model.Fighters;
import com.thronerush.model.PlayerId;

/** Les règles acceptent n'importe quel Fighter : la portée vient des stats, pas d'un test de type. */
class OtherFighterRulesTest {
    private static final float WIDTH = 4480f;
    private static final Box FLOOR = new Box(0f, 0f, WIDTH, 48f);
    private static final Arena ARENA = new Arena(List.of(FLOOR), List.of());

    /** Même placement : le chevalier n'atteint pas sa cible, la lame deux fois plus longue la touche. */
    @Test void longerReachHitsWhereTheKnightMisses() {
        assertEquals(CombatResult.Type.NONE, midAttackAt70Pixels(Fighters.knight(2200f, 48f, true, ARENA)).type());

        CombatResult result = midAttackAt70Pixels(Fighters.longReach(2200f, 48f, true, ARENA));
        assertEquals(CombatResult.Type.HIT, result.type());
        assertEquals(PlayerId.P1, result.attacker());
    }

    @Test void matchGameplayKillsAndRespawnsAgainstAnotherFighter() {
        Fighter spear = Fighters.longReach(2200f, 48f, true, ARENA);
        Fighter knight = Fighters.knight(2270f, 48f, false, ARENA);
        Match match = new Match();
        MatchGameplay gameplay = new MatchGameplay(match, spear, knight, List.of(FLOOR), List.of(), WIDTH);
        spear.attack(AttackHeight.MID);
        spear.update(1.5f * FighterClass.KNIGHT.getStats().attackFrameDuration());

        assertTrue(gameplay.handleCombat(new CombatResolver().resolve(spear, knight)));
        assertTrue(knight.isDead());
        assertEquals(PlayerId.P1, match.getPriority());
        gameplay.update(1f);
        assertFalse(knight.isDead());
        assertEquals(RespawnPolicy.respawnX(match.getCurrentScreen(), PlayerId.P1, knight), knight.getX());
    }

    /** Le défenseur, un chevalier immobile, a sa hurtbox de 2260 à 2280. */
    private static CombatResult midAttackAt70Pixels(Fighter attacker) {
        Fighter defender = Fighters.knight(2270f, 48f, false, ARENA);
        attacker.attack(AttackHeight.MID);
        attacker.update(1.5f * FighterClass.KNIGHT.getStats().attackFrameDuration());
        return new CombatResolver().resolve(attacker, defender);
    }
}
