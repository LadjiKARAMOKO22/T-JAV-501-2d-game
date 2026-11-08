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
  /** Identifiant croissant : distingue deux coups, même si aucun repos n'a été observé. */
  private long attackSequence;
  /** Blocage de parade ; son horloge avance seulement avec la simulation non suspendue. */
  private float parryRemaining;
  /** Une mort fige la physique ; son temps sert uniquement à l'animation non bouclée. */
  private boolean dead;
  private float deathElapsed;
  /** Change à chaque réapparition pour réinitialiser aussi le renderer entre deux dessins. */
  private long lifeSequence;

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
    if (dead || isAttacking() || isParryBlocked()) return;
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
    if (dead || isParryBlocked() || isAttacking() || isRolling() || !isOnGround()) {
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
    if (dead || isParryBlocked() || isAttacking() || isRolling() || !isOnGround()) {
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
    if (dead || isAttacking() || isParryBlocked()) return;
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
    if (dead || isParryBlocked() || isAttacking() || isRolling() || !isOnGround() || isRising()) return;
    attackHeight = height;
    attackSequence++;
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
    if (dead) {
      deathElapsed += delta;
      return; // Le cadavre ne conserve ni déplacement ni lame dangereuse.
    }
    // Pas d'intention mémorisée pendant le blocage. La gravité continue ensuite normalement.
    if (isParryBlocked()) {
      parryRemaining = Math.max(0f, parryRemaining - delta);
      // Les soustractions de float peuvent laisser quelques nanosecondes après 0,3 s.
      // Cette tolérance évite de bloquer une image supplémentaire pour ce résidu numérique.
      if (parryRemaining < 0.000001f) parryRemaining = 0f;
    }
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

  /** @return numéro du dernier coup accepté ; zéro avant la première attaque. */
  public long getAttackSequence() { return attackSequence; }

  /** @return true tant que les commandes doivent être ignorées après une parade. */
  public boolean isParryBlocked() { return parryRemaining > 0f; }

  /**
   * Applique une décision déjà prise par CombatResolver, sans résoudre de collision ici.
   * Le coup est annulé : sa lame ne peut pas réapparaître après le blocage.
   * @param displacement recul signé (négatif vers la gauche), en pixels
   * @param duration durée de blocage en secondes
   * @param minX première abscisse autorisée pour le centre du corps
   * @param maxX dernière abscisse autorisée pour le centre du corps
   */
  public void applyParry(float displacement, float duration, float minX, float maxX) {
    if (dead) return;
    x = Math.max(minX, Math.min(maxX, x + displacement));
    attackHeight = null;
    attackElapsed = 0f;
    velocityX = 0f;
    rollTimer = 0f;
    crouching = false;
    parryRemaining = duration;
  }

  /** @return true entre le coup fatal et la réapparition effective. */
  public boolean isDead() { return dead; }

  /** @return temps de simulation depuis le décès, figé pendant la pause. */
  public float getDeathElapsed() { return deathElapsed; }

  /** @return génération de vie utilisée par le renderer, sans réinitialiser les statistiques du match. */
  public long getLifeSequence() { return lifeSequence; }

  /** @return niveau du sol déjà utilisé par la physique de cette instance. */
  public float getGroundY() { return groundY; }

  /**
   * Déclenche une seule mort et efface les intentions physiques en cours.
   * @return false si le chevalier était déjà mort, true pour un nouveau décès
   */
  public boolean die() {
    if (dead) return false;
    resetActions();
    dead = true;
    deathElapsed = 0f;
    return true;
  }

  /**
   * Replace le personnage au sol, prêt à recevoir de nouvelles commandes.
   * Les numéros de coups restent croissants pour ne pas réactiver un coup mémorisé par l'arbitre.
   * @param spawnX centre horizontal validé par les règles de placement
   * @param floorY surface praticable, dans les coordonnées du modèle
   * @param right orientation vers l'adversaire vivant
   */
  public void respawn(float spawnX, float floorY, boolean right) {
    resetActions();
    x = spawnX;
    y = groundY = floorY;
    facingRight = right;
    dead = false;
    deathElapsed = 0f;
    lifeSequence++;
  }

  /** Efface les actions temporaires ; les compteurs persistants appartiennent à Match. */
  private void resetActions() {
    velocityX = velocityY = 0f;
    rollTimer = parryRemaining = attackElapsed = 0f;
    attackHeight = null;
    crouching = false;
  }

  /**
   * Maintient le corps entier dans un intervalle autorisé, indépendamment du sprite 120x80.
   * @param left bord gauche autorisé pour la hurtbox
   * @param right bord droit autorisé pour la hurtbox
   */
  public void constrainTo(float left, float right) {
    if (dead) return;
    Box body = getHurtbox();
    float minimum = left + x - body.x();
    float maximum = right - (body.x() + body.width() - x);
    x = Math.max(minimum, Math.min(maximum, x));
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
