package com.thronerush.rules;

import java.util.function.Consumer;

import com.thronerush.model.Fighter;

/**
 * Boucle de simulation d'une manche : fait avancer les deux combattants, résout leurs échanges
 * et applique les conséquences (recul de parade, kill, réapparition). Java pur, sans LibGDX :
 * l'écran de jeu l'appelle à chaque image, les tests l'appellent sans fenêtre.
 */
public final class CombatLoop {
    /**
     * Sous-pas pendant un échange ou une attente de réapparition. 1/120 s est dix fois plus court
     * qu'une image d'attaque : même un grand delta traverse les fenêtres actives.
     */
    private static final float EXCHANGE_STEP = 1f / 120f;
    /** Demi-largeur du corps : garder son centre à cette distance des bords évite de le repousser hors carte. */
    private static final float BODY_HALF_WIDTH = 10f;

    private final Fighter first;
    private final Fighter second;
    private final CombatResolver resolver;
    private final float arenaWidth;
    /** Règles de match, ou null pour simuler le combat seul. */
    private final MatchGameplay gameplay;
    private final Consumer<CombatResult> events;

    /**
     * Combat seul, sans règles de match (pas de kill ni de réapparition).
     * @param first combattant J1
     * @param second combattant J2
     * @param resolver arbitre des échanges, neuf à chaque manche
     * @param arenaWidth largeur physique de la carte, en pixels
     * @param events reçoit chaque coup et chaque parade une seule fois
     */
    public CombatLoop(Fighter first, Fighter second, CombatResolver resolver, float arenaWidth,
                      Consumer<CombatResult> events) {
        this(first, second, resolver, arenaWidth, null, events);
    }

    /**
     * Combat et règles de match.
     * @param gameplay conséquences des coups sur le match, ou null pour tester le combat isolément
     */
    public CombatLoop(Fighter first, Fighter second, CombatResolver resolver, float arenaWidth,
                      MatchGameplay gameplay, Consumer<CombatResult> events) {
        if (first == null || second == null || resolver == null || events == null) {
            throw new IllegalArgumentException("combattants, arbitre et destinataire obligatoires");
        }
        this.first = first;
        this.second = second;
        this.resolver = resolver;
        this.arenaWidth = arenaWidth;
        this.gameplay = gameplay;
        this.events = events;
    }

    /**
     * Simule un temps de jeu non suspendu, découpé en sous-pas si nécessaire.
     * @param delta secondes à simuler, finies et positives ou nulles (0 en pause : rien ne bouge)
     */
    public void advance(float delta) {
        if (!Float.isFinite(delta) || delta < 0f) throw new IllegalArgumentException("delta invalide");
        float remaining = delta;
        while (remaining > 0f) {
            float step = needsShortStep() ? Math.min(remaining, EXCHANGE_STEP) : remaining;
            first.update(step);
            second.update(step);
            if (gameplay != null) gameplay.update(step);
            resolve();
            remaining -= step;
        }
    }

    /**
     * Pendant un échange ou une attente de réapparition, il faut un sous-pas court pour ne rater ni une
     * fenêtre de coup ni l'expiration du délai. Sinon, on garde le pas de physique historique.
     */
    private boolean needsShortStep() {
        boolean exchange = first.isAttacking() || second.isAttacking()
                || first.isParryBlocked() || second.isParryBlocked();
        boolean waiting = gameplay != null && gameplay.isWaitingForRespawn();
        return exchange || waiting;
    }

    /** Résout l'échange de ce sous-pas et transmet les coups et parades (ni l'absence de contact, ni l'esquive). */
    private void resolve() {
        CombatResult result = resolver.resolve(first, second);
        boolean hit = result.type() == CombatResult.Type.HIT;
        boolean parry = result.type() == CombatResult.Type.PARRY;
        if (!hit && !parry) return;
        if (parry) pushApart();
        if (gameplay != null) {
            gameplay.handleCombat(result);
            gameplay.constrainProgression();
        }
        events.accept(result);
    }

    /**
     * Recul de parade. On éloigne les corps selon leur position, pas selon leur numéro ni leur regard.
     * En cas de centres confondus, chacun recule selon son propre regard : même deux états identiques
     * ne sont pas départagés par leur numéro de joueur. Aucun solveur d'obstacles n'existe encore.
     */
    private void pushApart() {
        float direction = first.getX() < second.getX() ? -1f
                : first.getX() > second.getX() ? 1f : first.isFacingRight() ? -1f : 1f;
        float secondDirection = first.getX() == second.getX()
                ? (second.isFacingRight() ? -1f : 1f) : -direction;
        float minX = BODY_HALF_WIDTH;
        float maxX = arenaWidth - BODY_HALF_WIDTH;
        first.applyParry(direction * CombatResolver.PARRY_DISTANCE, CombatResolver.PARRY_DURATION, minX, maxX);
        second.applyParry(secondDirection * CombatResolver.PARRY_DISTANCE, CombatResolver.PARRY_DURATION, minX, maxX);
    }
}
