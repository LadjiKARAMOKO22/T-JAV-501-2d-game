package com.thronerush.view.input;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerMapping;
import com.thronerush.input.command.Command;
import com.thronerush.model.Knight;
import com.thronerush.model.PlayerId;

/** Manettes simulées : aucune manette physique ni backend gdx-controllers n'est nécessaire. */
class GamepadsTest {
    /** Codes tous différents : le test ne dépend pas de l'ordre des paramètres du mapping. */
    private static final ControllerMapping MAPPING =
            new ControllerMapping(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19) { };

    /** Manette factice : boutons enfoncés, axes et branchement modifiables par le test. */
    private static final class FakePad {
        final Set<Integer> buttons = new HashSet<>();
        final Map<Integer, Float> axes = new HashMap<>();
        boolean connected = true;
        final Controller controller = (Controller) Proxy.newProxyInstance(
                Controller.class.getClassLoader(), new Class<?>[]{Controller.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getButton" -> buttons.contains((Integer) args[0]);
                    case "getAxis" -> axes.getOrDefault((Integer) args[0], 0f);
                    case "isConnected" -> connected;
                    case "getMapping" -> MAPPING;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private final List<Controller> plugged = new ArrayList<>();
    private final Gamepads gamepads = new Gamepads(() -> plugged);

    @Test void pressedOnlyOnTheFrameTheButtonGoesDown() {
        FakePad pad = plug();
        pad.buttons.add(MAPPING.buttonX);
        gamepads.update();
        assertTrue(gamepads.of(PlayerId.P1).isPressed(PadInput.X));
        gamepads.update();
        assertTrue(gamepads.of(PlayerId.P1).isHeld(PadInput.X));
        assertFalse(gamepads.of(PlayerId.P1).isPressed(PadInput.X), "un maintien ne répète pas le coup");
        pad.buttons.clear();
        gamepads.update();
        pad.buttons.add(MAPPING.buttonX);
        gamepads.update();
        assertTrue(gamepads.of(PlayerId.P1).isPressed(PadInput.X), "un nouvel appui est un nouveau front");
    }

    @Test void stickIgnoresRestNoiseAndMergesWithDpad() {
        FakePad pad = plug();
        pad.axes.put(MAPPING.axisLeftX, 0.2f);
        pad.axes.put(MAPPING.axisLeftY, -0.1f);
        gamepads.update();
        for (PadInput direction : List.of(PadInput.LEFT, PadInput.RIGHT, PadInput.UP, PadInput.DOWN)) {
            assertFalse(gamepads.of(PlayerId.P1).isHeld(direction), direction + " dans la zone morte");
        }
        pad.axes.put(MAPPING.axisLeftX, -0.9f);
        pad.axes.put(MAPPING.axisLeftY, 0.8f);
        gamepads.update();
        assertTrue(gamepads.of(PlayerId.P1).isHeld(PadInput.LEFT));
        assertTrue(gamepads.of(PlayerId.P1).isHeld(PadInput.DOWN), "Y positif = stick vers le bas");
        pad.axes.clear();
        pad.buttons.add(MAPPING.buttonDpadRight);
        gamepads.update();
        assertTrue(gamepads.of(PlayerId.P1).isHeld(PadInput.RIGHT));
    }

    @Test void slotsStayStableWhenAPadIsUnplugged() {
        FakePad first = plug();
        FakePad second = plug();
        second.buttons.add(MAPPING.buttonA);
        gamepads.update();
        assertTrue(gamepads.of(PlayerId.P2).isHeld(PadInput.A));
        assertFalse(gamepads.of(PlayerId.P1).isHeld(PadInput.A));

        first.connected = false;
        plugged.remove(first.controller);
        gamepads.update();
        assertTrue(gamepads.of(PlayerId.P2).isHeld(PadInput.A), "J2 garde sa manette");
        assertFalse(gamepads.of(PlayerId.P1).isHeld(PadInput.A), "J1 n'hérite pas de celle de J2");

        FakePad replacement = plug();
        replacement.buttons.add(MAPPING.buttonY);
        gamepads.update();
        assertTrue(gamepads.of(PlayerId.P1).isHeld(PadInput.Y), "la nouvelle manette prend la place libre");
    }

    @Test void menusListenToEveryPadIncludingExtraOnes() {
        plug();
        plug();
        FakePad third = plug();
        third.buttons.add(MAPPING.buttonStart);
        gamepads.update();
        assertTrue(gamepads.any().isPressed(PadInput.START));
        assertFalse(gamepads.of(PlayerId.P1).isHeld(PadInput.START));
        assertFalse(gamepads.of(PlayerId.P2).isHeld(PadInput.START));
    }

    @Test void keyboardAndPadMergeIntoOneMoveCommand() {
        FakePad pad = plug();
        pad.buttons.add(MAPPING.buttonDpadRight);
        pad.buttons.add(MAPPING.buttonY);
        gamepads.update();
        ActionSource idleKeyboard = new ActionSource() {
            @Override public boolean isHeld(Action action) { return false; }
            @Override public boolean isPressed(Action action) { return false; }
        };
        PlayerController controller = new PlayerController(
                ActionSource.anyOf(idleKeyboard, new GamepadSource(gamepads, PlayerId.P1)));
        List<Command> commands = controller.poll();
        Knight knight = new Knight(0f, 48f, 48f);
        for (Command command : commands) command.execute(knight);
        knight.update(0.1f);
        assertTrue(knight.isAttacking(), "Y déclenche l'attaque haute");
        assertEquals(1, commands.stream().filter(c -> c.getClass().getSimpleName().equals("MoveCommand")).count());
    }

    @Test void noPadMeansEverythingReleased() {
        gamepads.update();
        for (PadInput input : PadInput.values()) {
            assertFalse(gamepads.of(PlayerId.P1).isHeld(input));
            assertFalse(gamepads.any().isPressed(input));
        }
    }

    private FakePad plug() {
        FakePad pad = new FakePad();
        plugged.add(pad.controller);
        return pad;
    }
}
