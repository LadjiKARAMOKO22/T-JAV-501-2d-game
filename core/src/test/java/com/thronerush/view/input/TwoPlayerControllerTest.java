package com.thronerush.view.input;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.thronerush.input.command.Command;
import com.thronerush.model.*;

/** Vérifie les deux configurations sur le même clavier et l'indépendance des instances métier. */
class TwoPlayerControllerTest {
    /** Les contrôleurs ne consomment pas les entrées et ne déclenchent pas les touches de l'autre. */
    @Test void twoConfigurationsShareKeyboardWithoutSharingActions() {
        Input previous = Gdx.input;
        Set<Integer> held = new HashSet<>();
        Set<Integer> pressed = new HashSet<>();
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class},
            (proxy, method, args) -> {
                if (method.getName().equals("isKeyPressed")) return held.contains((Integer) args[0]);
                if (method.getName().equals("isKeyJustPressed")) return pressed.contains((Integer) args[0]);
                throw new UnsupportedOperationException(method.getName());
            });
        try {
            KeyController p1 = new KeyController(Input.Keys.A, Input.Keys.D, Input.Keys.S, Input.Keys.J, Input.Keys.W);
            KeyController p2 = new KeyController(Input.Keys.LEFT, Input.Keys.RIGHT, Input.Keys.DOWN,
                    Input.Keys.L, Input.Keys.UP, Input.Keys.SPACE, Input.Keys.P);
            for (AttackHeight height : AttackHeight.values()) {
                held.clear(); pressed.clear();
                Knight first = new Knight(2080f, 48f, 48f);
                Knight second = new Knight(2400f, 48f, 48f, false);
                assertTrue(first.isFacingRight());
                assertFalse(second.isFacingRight());
                assertFalse(second.isMoving());
                if (height == AttackHeight.LOW) held.add(Input.Keys.DOWN);
                pressed.add(height == AttackHeight.HIGH ? Input.Keys.P : Input.Keys.SPACE);
                apply(p1, first); apply(p2, second);
                assertFalse(first.isAttacking());
                assertEquals(height, second.getAttackHeight());
                second.update(0.1f);
                assertEquals(0f, first.getAttackElapsed());
                assertEquals(0.1f, second.getAttackElapsed(), 0.0001f);
                second.update(1f);
                // Le maintien des touches d'attaque ne doit pas produire un nouveau coup.
                pressed.clear(); held.add(Input.Keys.SPACE); held.add(Input.Keys.P);
                apply(p2, second);
                assertFalse(second.isAttacking());
            }
            // Vérifie aussi le routage réel des touches haut/bas/L, et non seulement les méthodes métier.
            for (int key : new int[]{Input.Keys.UP, Input.Keys.DOWN, Input.Keys.L}) {
                held.clear(); pressed.clear();
                held.add(key); pressed.add(key);
                Knight idle = new Knight(2080f, 48f, 48f);
                Knight controlled = new Knight(2400f, 48f, 48f, false);
                apply(p1, idle); apply(p2, controlled);
                controlled.update(0.1f);
                assertFalse(idle.isRising());
                assertFalse(idle.isRolling());
                assertFalse(idle.isCrouching());
                if (key == Input.Keys.UP) assertTrue(controlled.isRising());
                if (key == Input.Keys.DOWN) assertTrue(controlled.isCrouching());
                if (key == Input.Keys.L) assertTrue(controlled.isRolling());
            }
            // M n'a aucun rôle d'attaque pour J2.
            held.clear(); pressed.clear(); pressed.add(Input.Keys.M);
            Knight noAttack = new Knight(2400f, 48f, 48f, false);
            apply(p2, noAttack);
            assertFalse(noAttack.isAttacking());
            held.clear(); pressed.clear();
            Knight first = new Knight(2080f, 48f, 48f);
            Knight second = new Knight(2400f, 48f, 48f, false);
            held.add(Input.Keys.D); held.add(Input.Keys.LEFT);
            apply(p1, first); apply(p2, second);
            first.update(0.1f); second.update(0.1f);
            assertTrue(first.getX() > 2080f);
            assertTrue(second.getX() < 2400f);
            pressed.add(Input.Keys.F); pressed.add(Input.Keys.P);
            apply(p1, first); apply(p2, second);
            assertEquals(AttackHeight.MID, first.getAttackHeight());
            assertEquals(AttackHeight.HIGH, second.getAttackHeight());
            first.update(Knight.STATS.attackFrameDuration());
            second.update(2 * Knight.STATS.attackFrameDuration());
            assertNotNull(first.getAttackHitbox());
            assertNotNull(second.getAttackHitbox());
            assertTrue(first.getAttackHitbox().x() >= first.getX());
            assertTrue(second.getAttackHitbox().x() + second.getAttackHitbox().width() <= second.getX());
            // Une nouvelle demande de coup ne remplace pas celui déjà en cours.
            pressed.clear(); pressed.add(Input.Keys.SPACE);
            apply(p2, second);
            assertEquals(AttackHeight.HIGH, second.getAttackHeight());
        } finally {
            Gdx.input = previous;
        }
    }

    /** Les mouvements de J2 réutilisent les commandes et la physique de J1 sans affecter celui-ci. */
    @Test void secondPlayerJumpCrouchAndRollRemainIndependent() {
        Knight first = new Knight(2080f, 48f, 48f);
        Knight second = new Knight(2400f, 48f, 48f, false);
        second.jump(); second.update(0.1f);
        assertTrue(second.isRising());
        assertEquals(48f, first.getY());
        second.update(2f);
        second.crouch(true);
        assertEquals(22f, second.getHurtbox().height());
        assertEquals(36f, first.getHurtbox().height());
        second.crouch(false); second.roll(); second.update(0.1f);
        assertTrue(second.getX() < 2400f);
        assertFalse(first.isRolling());
    }

    /** Exécute uniquement les commandes du contrôleur sur l'instance qui lui est associée. */
    private void apply(KeyController controller, Knight knight) {
        for (Command command : controller.poll()) command.execute(knight);
    }
}
