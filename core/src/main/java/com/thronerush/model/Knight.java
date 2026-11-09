package com.thronerush.model;

import com.thronerush.config.GameConfig;

/** Chevalier du modèle : position, vitesse et direction. Java pur, sans LibGDX. */
public class Knight {
  private float x, y;
  private float velocityX;
  private float velocityY;
  /** Décor contre lequel le chevalier se cogne et sur lequel il se pose. */
  private final Arena arena;
  private boolean facingRight = true;
  private boolean crouching;
  /** Temps restant de la roulade en cours, en secondes. 0 = pas de roulade. */
  private float rollTimer;
  /** null hors attaque ; le modèle fournit aussi l'horloge du renderer. */
  private AttackHeight attackHeight;
  private float attackElapsed;
  /** Temps de protection restant après une réapparition, en secondes. 0 = vulnérable. */
  private float protectionTimer;

  /** Chevalier sur un sol plat infini à la hauteur {@code groundY}, tourné vers la droite. */
  public Knight(float x, float y, float groundY) {
    this(x, y, groundY, true);
  }

  /** Chevalier sur un sol plat infini à la hauteur {@code groundY} (voir {@link Arena#flatGround}). */
  public Knight(float x, float y, float groundY, boolean facingRight) {
    this(x, y, facingRight, Arena.flatGround(groundY));
  }

  /**
   * Initialise une orientation propre à chaque instance sans simuler un mouvement au démarrage.
   * @param x axe horizontal du personnage, lu depuis son point d'apparition
   * @param y bas de la cellule du sprite, dans le repère du jeu
   * @param facingRight true pour regarder à droite, false pour apparaître face à J1
   * @param arena décor de la partie
   */
  public Knight(float x, float y, boolean facingRight, Arena arena) {
    if (arena == null) throw new IllegalArgumentException("arène obligatoire");
    this.x = x;
    this.y = y;
    this.facingRight = facingRight;
    this.arena = arena;
  }

  /**
   * Replace le chevalier et efface tout mouvement ou action en cours (course, saut, roulade, coup).
   * Ne donne aucune protection : voir {@link #protect()}, réservé à la réapparition après une mort.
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
    protectionTimer = 0f;
  }

  /**
   * Protège le chevalier pendant {@link GameConfig#RESPAWN_PROTECTION} secondes après une mort :
   * il ne peut ni attaquer ni être touché, et clignote.
   */
  public void protect() {
    protectionTimer = GameConfig.RESPAWN_PROTECTION;
  }

  /** @return true pendant la protection de réapparition : il ne peut ni attaquer ni être touché */
  public boolean isProtected() {
    return protectionTimer > 0f;
  }

  /** @return secondes de protection restantes, 0 si vulnérable (sert aussi au clignotement) */
  public float getProtectionRemaining() {
    return protectionTimer;
  }

  /** @return true si le corps touche une zone mortelle de l'arène (fond d'un trou) */
  public boolean isInDeathZone() {
    return arena.isDeadly(body());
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

  /**
   * Sonde d'un pixel juste sous les pieds : un simple contact par le bord ne compte pas comme
   * chevauchement, donc le corps posé sur le sol ne le touche pas ; la sonde, elle, y entre.
   * Calculé à la demande, donc juste après la construction ou une réapparition.
   * Une plateforme ne porte que si les pieds sont au-dessus de son dessus (pas en la traversant).
   */
  public boolean isOnGround() {
    Box probe = new Box(x - KnightBoxes.bodyHalfWidth(), y - 1f, 2f * KnightBoxes.bodyHalfWidth(), 1f);
    for (Box solid : arena.getSolids()) {
      if (solid.overlaps(probe)) return true;
    }
    for (Box platform : arena.getPlatforms()) {
      if (y >= platform.top() && platform.overlaps(probe)) return true;
    }
    return false;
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
   * Lance un coup au sol, hors roulade, hors saut en cours de démarrage et hors protection de réapparition.
   * Annule la course pour ne pas reprendre une ancienne vitesse après le coup.
   * @param height hauteur ; LOW adopte la posture basse, les autres la posture debout
   */
  public void attack(AttackHeight height) {
    if (height == null) throw new IllegalArgumentException("hauteur d'attaque obligatoire");
    if (isProtected() || isAttacking() || isRolling() || !isOnGround() || isRising()) return;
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
   * Fait avancer le chevalier d'une image : minuteurs, puis axe X, puis axe Y.
   * Les deux axes sont résolus séparément pour savoir de quel côté le chevalier est entré dans un solide.
   * L'image qui termine un coup ne rejoue aucune action ignorée pendant celui-ci.
   * @param delta durée de l'image en secondes ; GameScreen la plafonne pour éviter de traverser un solide
   */
  public void update(float delta) {
    // 1. Minuteurs. Un coup en cours (même s'il se termine à cette image) bloque le déplacement horizontal.
    boolean attackingThisFrame = isAttacking();
    if (attackingThisFrame) {
      attackElapsed = Math.min(attackElapsed + delta, attackHeight.getDuration());
      if (attackElapsed >= attackHeight.getDuration()) {
        attackHeight = null;
        attackElapsed = 0f;
      }
    }
    float speedX = horizontalSpeed(attackingThisFrame);
    if (isRolling()) {
      rollTimer -= delta;              // le minuteur descend vers 0
    }
    protectionTimer = Math.max(0f, protectionTimer - delta);

    // 2. Axe X, un seul endroit pour la course et la roulade.
    moveHorizontally(speedX * delta);

    // 3. Axe Y : la gravité s'applique toujours, même pendant un coup.
    velocityY -= GameConfig.GRAVITY * delta;
    moveVertically(velocityY * delta);
  }

  /** @return vitesse horizontale de cette image : 0 en attaque ou accroupi, roulade, sinon course */
  private float horizontalSpeed(boolean attackingThisFrame) {
    if (attackingThisFrame) return 0f;
    if (isRolling()) return (facingRight ? 1f : -1f) * GameConfig.ROLL_SPEED;
    if (crouching) return 0f;
    return velocityX;
  }

  /**
   * Déplace en X puis colle le corps contre le mur touché, du côté d'où il arrive.
   * Un solide dans lequel le corps était déjà avant de bouger est ignoré : sinon un chevalier
   * placé dans le sol serait éjecté sur le côté au lieu d'être remonté par l'axe Y.
   */
  private void moveHorizontally(float dx) {
    if (dx == 0f) return;
    Box before = body();
    x += dx;
    for (Box solid : arena.getSolids()) {
      if (solid.overlaps(before) || !solid.overlaps(body())) continue;
      x = dx > 0f
          ? solid.x() - KnightBoxes.bodyHalfWidth()
          : solid.right() + KnightBoxes.bodyHalfWidth();
    }
  }

  /**
   * Déplace en Y. En descendant, pose les pieds sur le dessus du solide ; en montant, colle la tête
   * sous le plafond. Dans les deux cas la vitesse verticale tombe à 0.
   * Une plateforme ne retient que si les pieds étaient au-dessus de son dessus avant le déplacement.
   */
  private void moveVertically(float dy) {
    if (dy == 0f) return;
    float previousY = y;
    y += dy;
    // La boîte est recalculée à chaque solide : le précédent a peut-être déjà corrigé y.
    for (Box solid : arena.getSolids()) {
      if (!solid.overlaps(body())) continue;
      y = dy < 0f ? solid.top() : solid.y() - KnightBoxes.bodyHeight();
      velocityY = 0f;
    }
    if (dy < 0f) {
      for (Box platform : arena.getPlatforms()) {
        boolean crossedTop = previousY >= platform.top() && y < platform.top();
        if (crossedTop && body().overlapsHorizontally(platform)) {
          y = platform.top();
          velocityY = 0f;
        }
      }
    }
  }

  /** @return corps physique à la position actuelle */
  private Box body() {
    return KnightBoxes.body(x, y);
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
