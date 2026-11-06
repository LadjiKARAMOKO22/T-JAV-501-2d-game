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

/** Simule seulement les états de touches : aucune fenêtre ni dépendance de simulation supplémentaire. */
class KeyControllerAttackTest {
    /** Vérifie F, R, S+F, le maintien, l'ordre des commandes et la reprise des mouvements. */
    @Test void routesAttackKeysOnceAndPreservesMovementKeys() {
        Input previous = Gdx.input;
        Set<Integer> held = new HashSet<>();
        Set<Integer> pressed = new HashSet<>();
        // Le proxy remplace uniquement les deux lectures utilisées par le contrôleur.
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class},
            (proxy, method, args) -> {
                if (method.getName().equals("isKeyPressed")) return held.contains((Integer) args[0]);
                if (method.getName().equals("isKeyJustPressed")) return pressed.contains((Integer) args[0]);
                throw new UnsupportedOperationException(method.getName());
            });
        try {
            KeyController controller = new KeyController(Input.Keys.A, Input.Keys.D, Input.Keys.S, Input.Keys.J, Input.Keys.W);
            for (AttackHeight height : AttackHeight.values()) {
                held.clear();
                pressed.clear();
                if (height == AttackHeight.LOW) held.add(Input.Keys.S);
                pressed.add(height == AttackHeight.HIGH ? Input.Keys.R : Input.Keys.F);
                // Une demande simultanée de saut ou roulade ne doit pas interrompre le coup.
                pressed.add(Input.Keys.W);
                pressed.add(Input.Keys.J);
                held.add(Input.Keys.D);
                Knight knight = new Knight(0f, 48f, 48f);
                for (Command command : controller.poll()) command.execute(knight);
                assertEquals(height, knight.getAttackHeight());
                assertFalse(knight.isRolling());
                knight.update(1f);
                pressed.clear(); // Les touches restent maintenues mais ne sont plus nouvellement pressées.
                held.add(Input.Keys.F);
                held.add(Input.Keys.R);
                for (Command command : controller.poll()) command.execute(knight);
                assertFalse(knight.isAttacking());
            }
            held.clear();
            held.add(Input.Keys.D);
            pressed.add(Input.Keys.W);
            Knight knight = new Knight(0f, 48f, 48f);
            for (Command command : controller.poll()) command.execute(knight);
            knight.update(0.1f);
            assertTrue(knight.isRising());
            assertTrue(knight.getX() > 0f);
        } finally {
            Gdx.input = previous; // Ne pas laisser la simulation contaminer d'autres tests.
        }
    }
}
