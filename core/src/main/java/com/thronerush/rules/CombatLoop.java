package com.thronerush.rules;

import java.util.function.Consumer;

import com.thronerush.model.Fighter;

/**
 * Boucle de simulation d'une manche : fait avancer les deux combattants en sous-pas, résout leurs échanges
 * et applique le recul de parade. Les conséquences sur le match (kill, réapparition, limites d'écran)
 * sont déléguées à des {@link RoundRules}. Java pur, sans LibGDX : {@link Round} l'appelle à chaque image,
 * les tests l'appellent sans fenêtre.
 */
final class CombatLoop {
    /**
     * Sous-pas pendant un échange ou une attente de réapparition. 1/120 s est dix fois plus court
     * qu'une image d'attaque : même un grand delta traverse les fenêtres actives.
     */
    private static final float EXCHANGE_STEP = 1f / 120f;
    /** Demi-largeur du corps : garder son centre à cette distance des bords évite de le repousser hors carte. */
    private static final float BODY_HALF_WIDTH = 10f;

    /** Combattant de J1. */
    private final Fighter first;
    /** Combattant de J2. */
    private final Fighter second;
    /** Arbitre des échanges de lames, propre à la manche. */
    private final CombatResolver resolver;
    /** Largeur physique de la carte, en pixels : borne le recul de parade. */
    private final float arenaWidth;
    /** Règles de match, ou {@link RoundRules#NONE} pour simuler le combat seul. */
    private final RoundRules rules;
    /** Reçoit chaque coup et chaque parade une seule fois (sons, effets). */
    private final Consumer<CombatResult> events;

    /**
     * Combat seul, sans règles de match (pas de kill ni de réapparition).
     *
     * @param first combattant J1
     * @param second combattant J2
     * @param resolver arbitre des échanges, neuf à chaque manche
     * @param arenaWidth largeur physique de la carte, en pixels
     * @param events reçoit chaque coup et chaque parade une seule fois
     */
    CombatLoop(Fighter first, Fighter second, CombatResolver resolver, float arenaWidth,
               Consumer<CombatResult> events) {
        this(first, second, resolver, arenaWidth, RoundRules.NONE, events);
    }

    /**
     * Combat et règles de match.
     *
     * @param first combattant J1
     * @param second combattant J2
     * @param resolver arbitre des échanges, neuf à chaque manche
     * @param arenaWidth largeur physique de la carte, en pixels
     * @param rules conséquences des coups sur le match
     * @param events reçoit chaque coup et chaque parade une seule fois
     * @throws IllegalArgumentException si un argument objet vaut {@code null}
     */
    CombatLoop(Fighter first, Fighter second, CombatResolver resolver, float arenaWidth,
               RoundRules rules, Consumer<CombatResult> events) {
        if (first == null || second == null || resolver == null || rules == null || events == null) {
            throw new IllegalArgumentException("combattants, arbitre, règles et destinataire obligatoires");
        }
        this.first = first;
        this.second = second;
        this.resolver = resolver;
        this.arenaWidth = arenaWidth;
        this.rules = rules;
        this.events = events;
    }

    /**
     * Simule un temps de jeu non suspendu, découpé en sous-pas si nécessaire.
     *
     * @param delta secondes à simuler, finies et positives ou nulles (0 en pause : rien ne bouge)
     */
    void advance(float delta) {
        if (!Float.isFinite(delta) || delta < 0f) throw new IllegalArgumentException("delta invalide");
        float remaining = delta;
        while (remaining > 0f) {
            float step = needsShortStep() ? Math.min(remaining, EXCHANGE_STEP) : remaining;
            first.update(step);
            second.update(step);
            rules.afterStep(step);
            resolve();
            remaining -= step;
        }
    }

    /**
     * Pendant un échange ou une attente de réapparition, il faut un sous-pas court pour ne rater ni une
     * fenêtre de coup ni l'expiration du délai. Sinon, on garde le pas de physique historique.
     *
     * @return {@code true} s'il faut découper le temps en sous-pas de {@link #EXCHANGE_STEP}
     */
    private boolean needsShortStep() {
        boolean exchange = first.isAttacking() || second.isAttacking()
                || first.isParryBlocked() || second.isParryBlocked();
        return exchange || rules.isWaiting();
    }

    /** Résout l'échange de ce sous-pas et transmet les coups et parades (ni l'absence de contact, ni l'esquive). */
    private void resolve() {
        CombatResult result = resolver.resolve(first, second);
        boolean hit = result.type() == CombatResult.Type.HIT;
        boolean parry = result.type() == CombatResult.Type.PARRY;
        if (!hit && !parry) return;
        if (parry) pushApart();
        rules.afterExchange(result);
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
