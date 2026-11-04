package com.thronerush.model;

import com.thronerush.config.GameConfig;

/** Chevalier du modèle : position, vitesse et direction. Java pur, sans LibGDX. */
public class Knight {
  private float x, y;
  private float velocityX;
  private boolean facingRight = true;

  public Knight(float x, float y) {
    this.x = x;
    this.y = y;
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
    velocityX = direction * GameConfig.RUN_SPEED;
    if (direction != 0) {
      facingRight = direction > 0;
    }
  }

  public void update(float delta) {
    x += velocityX * delta; // Déplacement horizontal distance = vitesse * temps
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
    return velocityX != 0;
  }
}
