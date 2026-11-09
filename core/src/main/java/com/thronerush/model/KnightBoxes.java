package com.thronerush.model;

/**
 * Mesures locales centralisées des zones du chevalier, réutilisables pour chaque joueur.
 * Les dimensions du corps suivent les valeurs initiales demandées (20x36 et 20x22).
 * Les rectangles de lame sont des approximations du balayage visible dans colour1,
 * limitées à l'avant de l'axe x du sprite : elles doivent être affinées avec le debug.
 * Ce sont des AABB englobantes, pas des masques pixel parfaits ni des règles de dégâts.
 */
public final class KnightBoxes {
    // Le modèle est ancré au centre horizontal de la cellule et à son bord inférieur.
    private static final Box STANDING = new Box(-10f, 0f, 20f, 36f);
    private static final Box LOWERED = new Box(-10f, 0f, 20f, 22f);

    // Une boîte par image active, dans l'ordre. Y monte depuis le bas de la cellule 120x80.
    // HIGH : images 2 et 3 (indices à partir de zéro), arc large puis lame basse.
    private static final Box HIGH_FIRST = new Box(0f, 2f, 43f, 38f);
    private static final Box HIGH_SECOND = new Box(0f, 5f, 27f, 11f);
    // MID : images 1 et 2. Le bout visible atteint environ x+44 puis x+45, pas x+53.
    private static final Box MID_FIRST = new Box(0f, 0f, 44f, 42f);
    private static final Box MID_SECOND = new Box(1f, 0f, 44f, 35f);
    // LOW : images 1 et 2. La deuxième image ramène l'essentiel du balayage derrière l'axe.
    private static final Box LOW_FIRST = new Box(0f, 2f, 39f, 22f);
    private static final Box LOW_SECOND = new Box(0f, 5f, 12f, 5f);

    private KnightBoxes() { }

    /**
     * Corps physique contre le décor : toujours la taille debout, quelle que soit la posture.
     * Séparé de la hurtbox pour qu'un chevalier qui se relève ne puisse pas entrer dans un plafond.
     * @param x axe horizontal du chevalier
     * @param y pieds du chevalier
     */
    public static Box body(float x, float y) {
        return STANDING.at(x, y, true);
    }

    /** @return demi-largeur du corps physique, distance entre l'axe du chevalier et un mur qu'il touche */
    public static float bodyHalfWidth() {
        return STANDING.width() / 2f;
    }

    /** @return hauteur du corps physique, distance entre les pieds et un plafond qu'il touche */
    public static float bodyHeight() {
        return STANDING.height();
    }

    /**
     * @param knight personnage dont la position et la posture sont l'unique source de vérité
     * @return corps bas en roulade/accroupissement, corps debout sinon, y compris pendant un saut
     */
    public static Box hurtbox(Knight knight) {
        Box local = knight.isRolling() || knight.isCrouching() ? LOWERED : STANDING;
        return local.at(knight.getX(), knight.getY(), knight.isFacingRight());
    }

    /**
     * Réutilise la phase et le temps du modèle ; aucun minuteur de collision n'est créé.
     * Le calcul d'indice est celui des animations LibGDX : partie entière du temps / durée d'image.
     * @param knight personnage attaquant
     * @return boîte de lame dans le monde, ou null au repos, en préparation et au retour
     */
    public static Box attackHitbox(Knight knight) {
        if (knight.getAttackPhase() != AttackPhase.ACTIVE) return null;
        int frame = (int) (knight.getAttackElapsed() / AttackHeight.FRAME_DURATION);
        Box local = switch (knight.getAttackHeight()) {
            case HIGH -> frame == 2 ? HIGH_FIRST : HIGH_SECOND;
            case MID -> frame == 1 ? MID_FIRST : MID_SECOND;
            case LOW -> frame == 1 ? LOW_FIRST : LOW_SECOND;
        };
        return local.at(knight.getX(), knight.getY(), knight.isFacingRight());
    }
}
