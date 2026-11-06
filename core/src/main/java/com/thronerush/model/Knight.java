package com.thronerush.model;

import com.thronerush.config.GameConfig;

/** Chevalier du modèle : position, vitesse et direction. Java pur, sans LibGDX. */
public class Knight {
  private float x, y;
  private float velocityX;
  private float velocityY;
  private final float groundY; //! position verticale du sol sous le chevalier, pour la gravité fix pour l'instant
  private boolean facingRight = true;
  private boolean crouching;
  /** Temps restant de la roulade en cours, en secondes. 0 = pas de roulade. */
  private float rollTimer;

  public Knight(float x, float y, float groundY) {
    this.x = x;
    this.y = y;
    this.groundY = groundY;
  }

  /**
   * Fait courir le chevalier, ou l'arrête.
   *
   * @param direction -1 pour la gauche, 0 pour s'arrêter, +1 pour la droite
   * @throws IllegalArgumentException si la direction n'est pas -1, 0 ou 1
   */
  public void move(int direction) {
    if (direction < -1 || direction > 1) {
      throw new IllegalArgumentException("direction doit valoir -1, 0 ou 1 : " + direction);
    }
    if (direction != 0 && !isRolling()) {
      facingRight = direction > 0;
    }
    velocityX = direction * GameConfig.RUN_SPEED;
  }

  public boolean isOnGround() {
    return y <= groundY;
  }

  public void jump() {
    if (isRolling() || !isOnGround()) {
        return;
      }
    velocityY = GameConfig.JUMP_SPEED;
  }

  public boolean isRising() {
    return velocityY > 0;
  }

  public boolean isFalling() {
    return velocityY < 0;
  }
  public void roll() {
    if (isRolling() || !isOnGround()) {
      return; // déjà en train de rouler
    }
    rollTimer = GameConfig.ROLL_DURATION;
  }

  public boolean isRolling() {
    return rollTimer > 0;
  }

  /** @param down true pour s'accroupir, false pour se redresser */
  public void crouch(boolean down) {
    if(!isOnGround()){
      return; // ne peut pas s'accroupir en l'air
    }
    crouching = down;
  }

  public void update(float delta) {
    // Gravité
    velocityY -= GameConfig.GRAVITY * delta;
    y += velocityY * delta;
    if (y < groundY) {
      y = groundY;
      velocityY = 0;
    }
    if (isRolling()) {
      float direction = facingRight ? 1f : -1f;
      x += direction * GameConfig.ROLL_SPEED * delta;
      rollTimer -= delta;              // le minuteur descend vers 0
      return;                          // on ignore la course et l'accroupi
    }
    if(!crouching){
      x += velocityX * delta; // Déplacement horizontal distance = vitesse * temps
    }
  }

  public boolean isCrouching() {
    return crouching;
  }
  
  public float getX() {
    return x;
  }

  public float getY() {
    return y;
  }

  public boolean isFacingRight() {
    return facingRight;
  }

  public boolean isMoving() {
    return velocityX != 0 && !crouching;
  }

}
