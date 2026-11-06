package com.thronerush.input.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.thronerush.config.GameConfig;
import com.thronerush.model.Knight;

class MoveCommandTest {

    @Test
    void moveRightAdvancesAtRunSpeed() {
        Knight knight = new Knight(0f, 0f, 48);
        new MoveCommand(1).execute(knight);
        knight.update(1f);
        assertEquals(GameConfig.RUN_SPEED, knight.getX(), 0.001f);
        assertTrue(knight.isFacingRight());
    }

    @Test
    void moveLeftGoesBackAndFacesLeft() {
        Knight knight = new Knight(0f, 0f,48 );
        new MoveCommand(-1).execute(knight);
        knight.update(1f);
        assertEquals(-GameConfig.RUN_SPEED, knight.getX(), 0.001f);
        assertFalse(knight.isFacingRight());
    }

    @Test
    void stopKeepsPositionAndDirection() {
        Knight knight = new Knight(10f, 0f, 48);
        new MoveCommand(-1).execute(knight);
        new MoveCommand(0).execute(knight);
        knight.update(1f);
        assertEquals(10f, knight.getX(), 0.001f);
        assertFalse(knight.isMoving());
        assertFalse(knight.isFacingRight());
    }

    @Test
    void rejectsInvalidDirection() {
        Knight knight = new Knight(0f, 0f, 48);
        assertThrows(IllegalArgumentException.class, () -> new MoveCommand(5).execute(knight));
    }
}
