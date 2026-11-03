package com.thronerush.model;

public class Knight {
  private float x, y;
  private float velocityX;
  private boolean facingRight = true;

  public Knight(float x, float y) {
    this.x = x;
    this.y = y;
  }

  public void setVelocityX(float vx) {
    this.velocityX = vx;
    if (vx!=0){
      facingRight = vx > 0;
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
}
