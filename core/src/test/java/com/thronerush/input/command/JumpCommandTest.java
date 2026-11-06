package com.thronerush.input.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.thronerush.model.Knight;

public class JumpCommandTest {
  @Test
  void jumpGoesUp() {
      Knight knight = new Knight(0f, 48f, 48);
      new JumpCommand().execute(knight);
      knight.update(0.1f);
      assertTrue(knight.getY() > 48f);
      assertFalse(knight.isOnGround());
  }

  @Test
  void knightLandsBackOnGround() {
      Knight knight = new Knight(0f, 48f, 48);
      new JumpCommand().execute(knight);
      for (int i = 0; i < 120; i++) {         // 2 secondes à 60 images/s
          knight.update(1f / 60f);
      }
      assertEquals(48f, knight.getY(), 0.001f);
      assertTrue(knight.isOnGround());
  }

  @Test
  void noDoubleJump() {
      Knight once = new Knight(0f, 48f, 48);
      Knight twice = new Knight(0f, 48f, 48);
      new JumpCommand().execute(once);
      new JumpCommand().execute(twice);
      once.update(0.1f);
      twice.update(0.1f);
      new JumpCommand().execute(twice);       // 2e saut en l'air : doit être ignoré
      once.update(0.1f);
      twice.update(0.1f);
      assertEquals(once.getY(), twice.getY(), 0.001f);
  }

  @Test
  void cannotCrouchInTheAir() {
      Knight knight = new Knight(0f, 48f, 48);
      new JumpCommand().execute(knight);
      knight.update(0.1f);
      new CrouchCommand(true).execute(knight);
      assertFalse(knight.isCrouching());
  }

}
