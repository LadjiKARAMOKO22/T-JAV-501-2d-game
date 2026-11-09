package com.thronerush.model;

import com.thronerush.config.GameConfig;

/** Chevalier du modèle : position, vitesse et direction. Java pur, sans LibGDX. */
public class Knight {
  private float x, y;
  private float velocityX;
  private float velocityY;
  /** Décor contre lequel le chevalier se cogne et sur lequel il se pose. */
  private final Arena arena;
  /** Hauteur des pieds au sol de référence : MatchGameplay y replace le chevalier après un coup fatal. */
  private float groundY;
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
  /** Temps de protection restant après une réapparition, en secondes. 0 = vulnérable. */
  private float protectionTimer;

  /** Chevalier sur un sol plat infini à la hauteur {@code groundY}, tourné vers la droite. */
  public Knight(float x, float y, float groundY) {
    this(x, y, groundY, true);
  }

  /** Chevalier sur un sol plat infini à la hauteur {@code groundY} (voir {@link Arena#flatGround}). */
  public Knight(float x, float y, float groundY, boolean facingRight) {
    this(x, y, facingRight, Arena.flatGround(groundY));
    this.groundY = groundY;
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
    this.groundY = y;
    this.facingRight = facingRight;
    this.arena = arena;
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
    if (dead || isAttacking() || isParryBlocked()) return;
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
   * Lance un coup au sol, hors roulade, hors saut en cours de démarrage et hors protection de réapparition.
   * Annule la course pour ne pas reprendre une ancienne vitesse après le coup.
   * @param height hauteur ; LOW adopte la posture basse, les autres la posture debout
   */
  public void attack(AttackHeight height) {
    if (height == null) throw new IllegalArgumentException("hauteur d'attaque obligatoire");

    if (dead ||isParryBlocked() || isProtected() || isAttacking() || isRolling() || !isOnGround() || isRising()) return;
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
   * Fait avancer le chevalier d'une image : minuteurs, puis axe X, puis axe Y.
   * Les deux axes sont résolus séparément pour savoir de quel côté le chevalier est entré dans un solide.
   * L'image qui termine un coup ne rejoue aucune action ignorée pendant celui-ci.
   * @param delta durée de l'image en secondes ; GameScreen la plafonne pour éviter de traverser un solide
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
   * Ne donne aucune protection : voir {@link #protect()}, réservé à la réapparition après une mort.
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
    protectionTimer = 0f; // la protection est donnée à part, par protect(), seulement après une mort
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
