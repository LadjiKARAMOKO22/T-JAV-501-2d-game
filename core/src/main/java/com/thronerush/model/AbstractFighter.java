package com.thronerush.model;

import java.util.List;

import com.thronerush.config.GameConfig;

/**
 * État, physique, collisions et cycle de vie communs à tous les combattants, écrits une seule fois.
 * Une sous-classe ne fournit que ses {@link FighterStats} et, au besoin, redéfinit
 * {@link #computeAttackHitbox}. Toutes les autres méthodes sont {@code final} : chaque combattant
 * suit exactement la même physique et les mêmes règles d'action. Java pur, sans LibGDX.
 */
public abstract class AbstractFighter implements Fighter {
    /** Vitesses et boîtes de ce personnage. */
    private final FighterStats stats;
    /** Décor contre lequel le combattant se cogne et sur lequel il se pose. */
    private final Arena arena;
    private float x, y;
    private float velocityX;
    private float velocityY;
    private boolean facingRight;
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
    /** Temps restant avant de pouvoir relancer un coup, en secondes (voir {@link FighterStats#attackCooldown()}). */
    private float attackCooldownRemaining;

    /**
     * Initialise une orientation propre à chaque instance sans simuler un mouvement au démarrage.
     * @param x axe horizontal du personnage, lu depuis son point d'apparition
     * @param y bas de la cellule du sprite, dans le repère du jeu
     * @param facingRight true pour regarder à droite, false pour apparaître face à J1
     * @param arena décor de la partie
     * @param stats caractéristiques du personnage
     */
    protected AbstractFighter(float x, float y, boolean facingRight, Arena arena, FighterStats stats) {
        if (arena == null) throw new IllegalArgumentException("arène obligatoire");
        if (stats == null) throw new IllegalArgumentException("caractéristiques obligatoires");
        this.x = x;
        this.y = y;
        this.facingRight = facingRight;
        this.arena = arena;
        this.stats = stats;
    }

    @Override
    public final FighterStats getStats() {
        return stats;
    }

    /**
     * Protège le combattant pendant {@link GameConfig#RESPAWN_PROTECTION} secondes après une mort :
     * il ne peut ni attaquer ni être touché, et clignote.
     */
    @Override
    public final void protect() {
        protectionTimer = GameConfig.RESPAWN_PROTECTION;
    }

    /** @return true pendant la protection de réapparition : il ne peut ni attaquer ni être touché */
    @Override
    public final boolean isProtected() {
        return protectionTimer > 0f;
    }

    /** @return secondes de protection restantes, 0 si vulnérable (sert aussi au clignotement) */
    @Override
    public final float getProtectionRemaining() {
        return protectionTimer;
    }

    /** @return true si le corps touche une zone mortelle de l'arène (fond d'un trou) */
    @Override
    public final boolean isInDeathZone() {
        return arena.isDeadly(body());
    }

    /**
     * Fait courir le combattant, ou l'arrête.
     *
     * @param direction -1 pour la gauche, 0 pour s'arrêter, +1 pour la droite
     * @throws IllegalArgumentException si la direction n'est pas -1, 0 ou 1
     */
    @Override
    public final void move(int direction) {
        if (direction < -1 || direction > 1) {
            throw new IllegalArgumentException("direction doit valoir -1, 0 ou 1 : " + direction);
        }
        // Le coup verrouille la vitesse et le regard, même si une touche opposée est maintenue.
        if (dead || isAttacking() || isParryBlocked()) return;
        if (direction != 0 && !isRolling()) {
            facingRight = direction > 0;
        }
        velocityX = direction * stats.runSpeed();
    }

    /**
     * Sonde d'un pixel juste sous les pieds : un simple contact par le bord ne compte pas comme
     * chevauchement, donc le corps posé sur le sol ne le touche pas ; la sonde, elle, y entre.
     * Calculé à la demande, donc juste après la construction ou une réapparition.
     * Une plateforme ne porte que si les pieds sont au-dessus de son dessus (pas en la traversant).
     */
    @Override
    public final boolean isOnGround() {
        Box probe = new Box(x - bodyHalfWidth(), y - 1f, 2f * bodyHalfWidth(), 1f);
        for (Box solid : arena.getSolids()) {
            if (solid.overlaps(probe)) return true;
        }
        for (Box platform : arena.getPlatforms()) {
            if (y >= platform.top() && platform.overlaps(probe)) return true;
        }
        return false;
    }

    @Override
    public final void jump() {
        // Une attaque doit terminer son retour avant qu'un nouveau saut puisse démarrer.
        if (dead || isParryBlocked() || isAttacking() || isRolling() || !isOnGround()) return;
        velocityY = stats.jumpSpeed();
    }

    @Override
    public final boolean isRising() {
        return velocityY > 0;
    }

    @Override
    public final boolean isFalling() {
        return velocityY < 0;
    }

    @Override
    public final void roll() {
        // Une roulade ne peut pas annuler une attaque en cours, ni être relancée pendant une autre.
        if (dead || isParryBlocked() || isAttacking() || isRolling() || !isOnGround()) return;
        rollTimer = stats.rollDuration();
    }

    @Override
    public final boolean isRolling() {
        return rollTimer > 0;
    }

    /** @param down true pour s'accroupir, false pour se redresser */
    @Override
    public final void crouch(boolean down) {
        // La posture reste fixe pendant le coup ; S sera relu à sa fin.
        if (dead || isAttacking() || isParryBlocked()) return;
        if (!isOnGround()) return; // ne peut pas s'accroupir en l'air
        crouching = down;
    }

    /**
     * Lance un coup au sol, hors roulade, hors saut en cours de démarrage et hors protection de réapparition.
     * Refusé aussi tant que le temps de recharge du coup précédent n'est pas écoulé.
     * Annule la course pour ne pas reprendre une ancienne vitesse après le coup.
     * @param height hauteur ; LOW adopte la posture basse, les autres la posture debout
     */
    @Override
    public final void attack(AttackHeight height) {
        if (height == null) throw new IllegalArgumentException("hauteur d'attaque obligatoire");
        if (dead || isParryBlocked() || isProtected() || isAttacking() || isAttackCoolingDown()
                || isRolling() || !isOnGround() || isRising()) return;
        attackHeight = height;
        attackSequence++;
        attackElapsed = 0f;
        velocityX = 0f;
        crouching = height == AttackHeight.LOW;
    }

    /** @return true pendant les trois phases, y compris le retour. */
    @Override
    public final boolean isAttacking() {
        return attackHeight != null;
    }

    /** @return hauteur en cours, ou null hors attaque. */
    @Override
    public final AttackHeight getAttackHeight() {
        return attackHeight;
    }

    /** @return secondes écoulées, figées si la boucle de jeu est en pause. */
    @Override
    public final float getAttackElapsed() {
        return attackElapsed;
    }

    /** @return phase calculée avec le tempo du personnage, ou NONE hors attaque. */
    public final AttackPhase getAttackPhase() {
        return isAttacking() ? attackHeight.phaseAt(attackElapsed, stats.attackFrameDuration()) : AttackPhase.NONE;
    }

    /**
     * Fait avancer le combattant d'une image : minuteurs, puis axe X, puis axe Y.
     * Les deux axes sont résolus séparément pour savoir de quel côté le corps est entré dans un solide.
     * L'image qui termine un coup ne rejoue aucune action ignorée pendant celui-ci.
     * @param delta durée de l'image en secondes ; GameScreen la plafonne pour éviter de traverser un solide
     */
    @Override
    public final void update(float delta) {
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
        // Avant le coup en cours : une recharge lancée à cette image ne doit pas déjà être entamée.
        attackCooldownRemaining = Math.max(0f, attackCooldownRemaining - delta);
        // 1. Minuteurs. Un coup en cours (même s'il se termine à cette image) bloque le déplacement horizontal.
        boolean attackingThisFrame = isAttacking();
        if (attackingThisFrame) {
            attackElapsed = Math.min(attackElapsed + delta, attackHeight.getDuration(stats.attackFrameDuration()));
            if (attackElapsed >= attackHeight.getDuration(stats.attackFrameDuration())) {
                endAttack();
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
        if (isRolling()) return (facingRight ? 1f : -1f) * stats.rollSpeed();
        if (crouching) return 0f;
        return velocityX;
    }

    /**
     * Déplace en X puis colle le corps contre le mur touché, du côté d'où il arrive.
     * Un solide dans lequel le corps était déjà avant de bouger est ignoré : sinon un combattant
     * placé dans le sol serait éjecté sur le côté au lieu d'être remonté par l'axe Y.
     */
    private void moveHorizontally(float dx) {
        if (dx == 0f) return;
        Box before = body();
        x += dx;
        for (Box solid : arena.getSolids()) {
            if (solid.overlaps(before) || !solid.overlaps(body())) continue;
            x = dx > 0f ? solid.x() - bodyHalfWidth() : solid.right() + bodyHalfWidth();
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
            y = dy < 0f ? solid.top() : solid.y() - stats.standingBox().height();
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

    /**
     * Corps physique contre le décor : toujours la taille debout, quelle que soit la posture.
     * Séparé de la hurtbox pour qu'un combattant qui se relève ne puisse pas entrer dans un plafond.
     * @return corps physique à la position actuelle
     */
    private Box body() {
        return stats.standingBox().at(x, y, true);
    }

    /** @return demi-largeur du corps physique, distance entre l'axe du combattant et un mur qu'il touche */
    private float bodyHalfWidth() {
        return stats.standingBox().width() / 2f;
    }

    /**
     * Zone du corps recalculée depuis la position et la posture actuelles, sans effet sur le jeu.
     * @return corps bas en roulade/accroupissement, corps debout sinon, y compris pendant un saut
     */
    @Override
    public final Box getHurtbox() {
        Box local = isRolling() || crouching ? stats.loweredBox() : stats.standingBox();
        return local.at(x, y, facingRight);
    }

    /** @return zone de lame uniquement pendant une phase active, ou null si elle n'est pas dangereuse. */
    @Override
    public final Box getAttackHitbox() {
        return getAttackPhase() == AttackPhase.ACTIVE ? computeAttackHitbox(attackHeight) : null;
    }

    /**
     * Point d'extension : boîte de lame pendant la phase active, dans le monde.
     * Par défaut, reprend la boîte de {@link FighterStats#attackFrames()} de l'image courante.
     * Le calcul d'indice est celui des animations LibGDX : partie entière du temps / durée d'image.
     * Une image hors de la fenêtre active (arrondi à une frontière) reprend la boîte la plus proche.
     * @param height hauteur du coup en cours, jamais null
     * @return boîte de lame dans le monde, jamais null
     */
    protected Box computeAttackHitbox(AttackHeight height) {
        List<Box> frames = stats.attackFrames().get(height);
        int frame = (int) (attackElapsed / stats.attackFrameDuration()) - height.getPreparationFrames();
        Box local = frames.get(Math.max(0, Math.min(frame, frames.size() - 1)));
        return local.at(x, y, facingRight);
    }

    /** @return numéro du dernier coup accepté ; zéro avant la première attaque. */
    @Override
    public final long getAttackSequence() {
        return attackSequence;
    }

    /** @return true tant que les commandes doivent être ignorées après une parade. */
    @Override
    public final boolean isParryBlocked() {
        return parryRemaining > 0f;
    }

    /**
     * Applique une décision déjà prise par CombatResolver, sans résoudre de collision ici.
     * Le coup est annulé : sa lame ne peut pas réapparaître après le blocage.
     * @param displacement recul signé (négatif vers la gauche), en pixels
     * @param duration durée de blocage en secondes
     * @param minX première abscisse autorisée pour le centre du corps
     * @param maxX dernière abscisse autorisée pour le centre du corps
     */
    @Override
    public final void applyParry(float displacement, float duration, float minX, float maxX) {
        if (dead) return;
        x = Math.max(minX, Math.min(maxX, x + displacement));
        endAttack();
        velocityX = 0f;
        rollTimer = 0f;
        crouching = false;
        parryRemaining = duration;
    }

    /** @return true entre le coup fatal et la réapparition effective. */
    @Override
    public final boolean isDead() {
        return dead;
    }

    /** @return temps de simulation depuis le décès, figé pendant la pause. */
    @Override
    public final float getDeathElapsed() {
        return deathElapsed;
    }

    /** @return génération de vie utilisée par le renderer, sans réinitialiser les statistiques du match. */
    @Override
    public final long getLifeSequence() {
        return lifeSequence;
    }

    /**
     * Déclenche une seule mort et efface les intentions physiques en cours.
     * @return false si le combattant était déjà mort, true pour un nouveau décès
     */
    @Override
    public final boolean die() {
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
    @Override
    public final void respawn(float spawnX, float floorY, boolean right) {
        resetActions();
        x = spawnX;
        y = floorY;
        facingRight = right;
        dead = false;
        deathElapsed = 0f;
        lifeSequence++;
        protectionTimer = 0f; // la protection est donnée à part, par protect(), seulement après une mort
    }

    /** @return true tant que le coup précédent recharge : un nouveau coup serait refusé. */
    public final boolean isAttackCoolingDown() {
        return attackCooldownRemaining > 0f;
    }

    /** Termine le coup en cours (fini ou paré) et lance son temps de recharge. Sans effet hors attaque. */
    private void endAttack() {
        if (attackHeight == null) return;
        attackHeight = null;
        attackElapsed = 0f;
        attackCooldownRemaining = stats.attackCooldown();
    }

    /** Efface les actions temporaires ; les compteurs persistants appartiennent à Match. */
    private void resetActions() {
        velocityX = velocityY = 0f;
        rollTimer = parryRemaining = attackElapsed = attackCooldownRemaining = 0f;
        attackHeight = null;
        crouching = false;
    }

    /**
     * Maintient le corps entier dans un intervalle autorisé, indépendamment de la taille du sprite.
     * @param left bord gauche autorisé pour la hurtbox
     * @param right bord droit autorisé pour la hurtbox
     */
    @Override
    public final void constrainTo(float left, float right) {
        if (dead) return;
        Box body = getHurtbox();
        float minimum = left + x - body.x();
        float maximum = right - (body.x() + body.width() - x);
        x = Math.max(minimum, Math.min(maximum, x));
    }

    @Override
    public final boolean isCrouching() {
        return crouching;
    }

    @Override
    public final float getX() {
        return x;
    }

    @Override
    public final float getY() {
        return y;
    }

    @Override
    public final boolean isFacingRight() {
        return facingRight;
    }

    @Override
    public final boolean isMoving() {
        return velocityX != 0 && !crouching;
    }
}
