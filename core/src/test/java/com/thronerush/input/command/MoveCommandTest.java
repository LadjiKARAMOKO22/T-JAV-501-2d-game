package com.thronerush.input.command;

import com.thronerush.model.Fighter;
import com.thronerush.model.FighterClass;
import com.thronerush.model.Fighters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;


class MoveCommandTest {

    @Test
    void moveRightAdvancesAtRunSpeed() {
        Fighter knight = Fighters.knight(0f, 0f, 48);
        new MoveCommand(1).execute(knight);
        knight.update(1f);
        assertEquals(FighterClass.KNIGHT.getStats().runSpeed(), knight.getX(), 0.001f);
        assertTrue(knight.isFacingRight());
    }

    @Test
    void moveLeftGoesBackAndFacesLeft() {
        Fighter knight = Fighters.knight(0f, 0f,48 );
        new MoveCommand(-1).execute(knight);
        knight.update(1f);
        assertEquals(-FighterClass.KNIGHT.getStats().runSpeed(), knight.getX(), 0.001f);
        assertFalse(knight.isFacingRight());
    }

    @Test
    void stopKeepsPositionAndDirection() {
        Fighter knight = Fighters.knight(10f, 0f, 48);
        new MoveCommand(-1).execute(knight);
        new MoveCommand(0).execute(knight);
        knight.update(1f);
        assertEquals(10f, knight.getX(), 0.001f);
        assertFalse(knight.isMoving());
        assertFalse(knight.isFacingRight());
    }

    @Test
    void rejectsInvalidDirection() {
        Fighter knight = Fighters.knight(0f, 0f, 48);
        assertThrows(IllegalArgumentException.class, () -> new MoveCommand(5).execute(knight));
    }
}
