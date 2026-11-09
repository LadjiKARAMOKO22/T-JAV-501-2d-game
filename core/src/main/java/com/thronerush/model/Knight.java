package com.thronerush.model;

import com.thronerush.config.GameConfig;

/** Chevalier du modèle : position, vitesse et direction. Java pur, sans LibGDX. */
public class Knight {
  private float x, y;
  private float velocityX;
  private float velocityY;
  private float groundY; //! position verticale du sol sous le chevalier, pour la gravité fix pour l'instant
  private boolean facingRight = true;
  private boolean crouching;
  /** Temps restant de la roulade en cours, en secondes. 0 = pas de roulade. */
  private float rollTimer;
  /** null hors attaque ; le modèle fournit aussi l'horloge du renderer. */
  private AttackHeight attackHeight;
  private float attackElapsed;

  public Knight(float x, float y, float groundY) {
    this(x, y, groundY, true);
  }

  /**
   * Initialise une orientation propre à chaque instance sans simuler un mouvement au démarrage.
   * @param x axe horizontal du personnage, lu depuis son point d'apparition
   * @param y bas de la cellule du sprite, dans le repère du jeu
   * @param groundY niveau du sol déjà utilisé par la physique existante
   * @param facingRight true pour regarder à droite, false pour apparaître face à J1
   */
  public Knight(float x, float y, float groundY, boolean facingRight) {
    this.x = x;
    this.y = y;
    this.groundY = groundY;
    this.facingRight = facingRight;
  }

  /**
   * Replace le chevalier et efface tout mouvement ou action en cours (course, saut, roulade, coup).
   * @param x axe horizontal du personnage
   * @param y bas de la cellule du sprite, dans le repère du jeu
   * @param facingRight orientation à la réapparition
   */
  public void respawn(float x, float y, boolean facingRight) {
    this.x = x;
    this.y = y;
    this.facingRight = facingRight;
    velocityX = 0f;
    velocityY = 0f;
    crouching = false;
    rollTimer = 0f;
    attackHeight = null;
    attackElapsed = 0f;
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
    // Le coup verrouille la vitesse et le regard, même si une touche opposée est maintenue.
    if (isAttacking()) return;
    if (direction != 0 && !isRolling()) {
      facingRight = direction > 0;
    }
    velocityX = direction * GameConfig.RUN_SPEED;
  }

  public boolean isOnGround() {
    return y <= groundY;
  }

  public void jump() {
    // Une attaque doit terminer son retour avant qu'un nouveau saut puisse démarrer.
    if (isAttacking() || isRolling() || !isOnGround()) {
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
    // Une roulade ne peut pas annuler une attaque en cours.
    if (isAttacking() || isRolling() || !isOnGround()) {
      return; // déjà en train de rouler
    }
    rollTimer = GameConfig.ROLL_DURATION;
  }

  public boolean isRolling() {
    return rollTimer > 0;
  }

  /** @param down true pour s'accroupir, false pour se redresser */
  public void crouch(boolean down) {
    // La posture reste fixe pendant le coup ; S sera relu à sa fin.
    if (isAttacking()) return;
    if(!isOnGround()){
      return; // ne peut pas s'accroupir en l'air
    }
    crouching = down;
  }

  /**
   * Lance un coup au sol, hors roulade et hors saut en cours de démarrage.
   * Annule la course pour ne pas reprendre une ancienne vitesse après le coup.
   * @param height hauteur ; LOW adopte la posture basse, les autres la posture debout
   */
  public void attack(AttackHeight height) {
    if (height == null) throw new IllegalArgumentException("hauteur d'attaque obligatoire");
    if (isAttacking() || isRolling() || !isOnGround() || isRising()) return;
    attackHeight = height;
    attackElapsed = 0f;
    velocityX = 0f;
    crouching = height == AttackHeight.LOW;
  }

  /** @return true pendant les trois phases, y compris le retour. */
  public boolean isAttacking() { return attackHeight != null; }

  /** @return hauteur en cours, ou null hors attaque. */
  public AttackHeight getAttackHeight() { return attackHeight; }

  /** @return secondes écoulées, figées si la boucle de jeu est en pause. */
  public float getAttackElapsed() { return attackElapsed; }

  /** @return phase calculée à partir des timings partagés, ou NONE hors attaque. */
  public AttackPhase getAttackPhase() {
    return isAttacking() ? attackHeight.phaseAt(attackElapsed) : AttackPhase.NONE;
  }

  /**
   * Avance le coup avec delta en secondes sans déplacer le chevalier.
   * L'image qui termine un coup ne rejoue aucune action ignorée pendant celui-ci.
   * Hors attaque, la physique et les mouvements existants sont conservés.
   */
  public void update(float delta) {
    if (isAttacking()) {
      attackElapsed = Math.min(attackElapsed + delta, attackHeight.getDuration());
      if (attackElapsed >= attackHeight.getDuration()) {
        attackHeight = null;
        attackElapsed = 0f;
      }
      return;
    }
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

  /** @return zone du corps recalculée depuis la position et la posture actuelles, sans effet sur le jeu. */
  public Box getHurtbox() { return KnightBoxes.hurtbox(this); }

  /** @return zone de lame uniquement pendant une phase active, ou null si elle n'est pas dangereuse. */
  public Box getAttackHitbox() { return KnightBoxes.attackHitbox(this); }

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
