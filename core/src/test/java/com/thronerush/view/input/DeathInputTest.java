package com.thronerush.view.input;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.thronerush.input.command.Command;
import com.thronerush.model.Knight;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Vérifie avec le vrai contrôleur qu'un appui pendant la mort ne devient pas une commande différée. */
class DeathInputTest {
    /** Le maintien de l'attaque reste inoffensif au retour ; un nouvel appui est nécessaire pour J1 et J2. */
    @Test void heldAttackDuringDeathDoesNotReplayAfterRespawn() {
        Input previous = Gdx.input;
        Set<Integer> held = new HashSet<>();
        Set<Integer> pressed = new HashSet<>();
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "isKeyPressed" -> held.contains((Integer) args[0]);
                    case "isKeyJustPressed" -> pressed.contains((Integer) args[0]);
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        try {
            KeyController[] controllers = {
                new KeyController(Input.Keys.A, Input.Keys.D, Input.Keys.S, Input.Keys.J, Input.Keys.W),
                new KeyController(Input.Keys.LEFT, Input.Keys.RIGHT, Input.Keys.DOWN,
                        Input.Keys.L, Input.Keys.UP, Input.Keys.SPACE, Input.Keys.P)
            };
            for (int index = 0; index < controllers.length; index++) {
                int attack = index == 0 ? Input.Keys.F : Input.Keys.SPACE;
                held.clear(); pressed.clear(); held.add(attack); pressed.add(attack);
                Knight knight = new Knight(2200f, 48f, 48f);
                knight.die();
                for (Command command : controllers[index].poll()) command.execute(knight);
                assertFalse(knight.isAttacking());
                pressed.clear();
                knight.respawn(2300f, 48f, false);
                for (Command command : controllers[index].poll()) command.execute(knight);
                assertFalse(knight.isAttacking());
                pressed.add(attack);
                for (Command command : controllers[index].poll()) command.execute(knight);
                assertTrue(knight.isAttacking());
            }
        } finally {
            Gdx.input = previous;
        }
    }
}
