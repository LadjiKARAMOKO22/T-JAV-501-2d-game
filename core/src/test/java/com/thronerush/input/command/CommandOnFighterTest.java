package com.thronerush.input.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.thronerush.model.AttackHeight;
import com.thronerush.model.AttackPhase;
import com.thronerush.model.Box;
import com.thronerush.model.Fighter;
import com.thronerush.model.FighterStats;

/** Les commandes ne dépendent que du contrat Fighter : un faux combattant enregistre chaque appel. */
class CommandOnFighterTest {

    @Test void eachCommandCallsExactlyOneFighterMethod() {
        RecordingFighter fighter = new RecordingFighter();
        new MoveCommand(-1).execute(fighter);
        new JumpCommand().execute(fighter);
        new CrouchCommand(true).execute(fighter);
        new AttackCommand(AttackHeight.LOW).execute(fighter);
        new RollCommand().execute(fighter);
        assertEquals(List.of("move -1", "jump", "crouch true", "attack LOW", "roll"), fighter.calls);
    }

    /** Faux combattant : enregistre les intentions, n'a ni physique ni géométrie. */
    private static final class RecordingFighter implements Fighter {
        final List<String> calls = new ArrayList<>();

        @Override public void move(int direction) { calls.add("move " + direction); }
        @Override public void jump() { calls.add("jump"); }
        @Override public void crouch(boolean down) { calls.add("crouch " + down); }
        @Override public void attack(AttackHeight height) { calls.add("attack " + height); }
        @Override public void roll() { calls.add("roll"); }

        @Override public void update(float delta) { }
        @Override public boolean die() { return false; }
        @Override public void respawn(float x, float y, boolean facingRight) { }
        @Override public void protect() { }
        @Override public void applyParry(float displacement, float duration, float minX, float maxX) { }
        @Override public void constrainTo(float left, float right) { }
        @Override public boolean isOnGround() { return true; }
        @Override public Box getHurtbox() { return null; }
        @Override public Box getAttackHitbox() { return null; }
        @Override public FighterStats getStats() { return null; }
        @Override public float getX() { return 0f; }
        @Override public float getY() { return 0f; }
        @Override public boolean isFacingRight() { return true; }
        @Override public boolean isMoving() { return false; }
        @Override public boolean isRising() { return false; }
        @Override public boolean isFalling() { return false; }
        @Override public boolean isCrouching() { return false; }
        @Override public boolean isRolling() { return false; }
        @Override public boolean isAttacking() { return false; }
        @Override public AttackHeight getAttackHeight() { return null; }
        @Override public float getAttackElapsed() { return 0f; }
        @Override public AttackPhase getAttackPhase() { return AttackPhase.NONE; }
        @Override public boolean isAttackCoolingDown() { return false; }
        @Override public long getAttackSequence() { return 0L; }
        @Override public boolean isParryBlocked() { return false; }
        @Override public boolean isDead() { return false; }
        @Override public float getDeathElapsed() { return 0f; }
        @Override public long getLifeSequence() { return 0L; }
        @Override public boolean isProtected() { return false; }
        @Override public float getProtectionRemaining() { return 0f; }
        @Override public boolean isInDeathZone() { return false; }
    }
}
