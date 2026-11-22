package com.thronerush.rules;

import java.util.IdentityHashMap;
import java.util.Map;
import com.thronerush.model.AttackHeight;
import com.thronerush.model.Box;
import com.thronerush.model.Fighter;
import com.thronerush.model.PlayerId;

/**
 * Arbitre Java pur commun aux deux joueurs : lit les boîtes du modèle et la matrice du GDD.
 * Il mémorise uniquement les coups déjà résolus ; l'écran applique ensuite les conséquences.
 * Une instance appartient à une partie et ne lit ni clavier, ni animation, ni état du match.
 */
public final class CombatResolver {
    /** Recul demandé ; la physique peut le réduire à une limite du monde. */
    public static final float PARRY_DISTANCE = 24f;
    /** Durée du verrouillage des commandes après la rencontre des lames. */
    public static final float PARRY_DURATION = 0.3f;
    /** Dernier numéro de coup résolu pour chaque combattant, comparé par identité. */
    private final Map<Fighter, Long> resolved = new IdentityHashMap<>();

    /** Crée un arbitre sans mémoire : à créer neuf à chaque manche. */
    public CombatResolver() {
    }

    /**
     * Examine les DEUX directions avant toute consommation de coup : aucun ordre de joueur ne gagne.
     * Même hauteur : les lames doivent se chevaucher. Sinon deux coups corporels valides
     * au même instant produisent aussi une parade. Un seul contact valide donne un vainqueur.
     *
     * @param first combattant J1, distinct de J2
     * @param second combattant J2
     * @return décision de cet instant ; NONE si aucun contact nouveau n'est constaté
     */
    public CombatResult resolve(Fighter first, Fighter second) {
        // Un mort n'est ni une cible ni un attaquant : même une ancienne géométrie est ignorée.
        if (first.isDead() || second.isDead()) {
            return new CombatResult(CombatResult.Type.NONE, null, null, null, null);
        }
        Box a = availableHitbox(first);
        Box b = availableHitbox(second);
        boolean contactA = a != null && a.overlaps(second.getHurtbox());
        boolean contactB = b != null && b.overlaps(first.getHurtbox());
        boolean hitA = contactA && canHit(first.getAttackHeight(), second);
        boolean hitB = contactB && canHit(second.getAttackHeight(), first);
        boolean blades = a != null && b != null
                && first.getAttackHeight() == second.getAttackHeight() && a.overlaps(b);
        CombatResult.Type type = blades || (hitA && hitB) ? CombatResult.Type.PARRY
                : hitA || hitB ? CombatResult.Type.HIT
                : contactA || contactB ? CombatResult.Type.EVADED : CombatResult.Type.NONE;
        PlayerId attacker = type == CombatResult.Type.HIT ? (hitA ? PlayerId.P1 : PlayerId.P2) : null;
        PlayerId defender = attacker == null ? null : (hitA ? PlayerId.P2 : PlayerId.P1);
        CombatResult result = new CombatResult(type, attacker, defender,
                first.getAttackHeight(), second.getAttackHeight());
        if (type == CombatResult.Type.HIT || type == CombatResult.Type.PARRY) {
            // L'échange est terminé : le coup perdant déjà engagé ne peut pas gagner au sous-pas suivant.
            // DeathRules applique ensuite la conséquence mortelle, en dehors de cet arbitre logique.
            consume(first);
            consume(second);
        }
        return result;
    }

    /**
     * Donne la lame d'un attaquant si son coup n'a pas encore été résolu.
     *
     * @param fighter attaquant à examiner
     * @return sa boîte active existante, sauf si ce numéro de coup a déjà été résolu
     */
    private Box availableHitbox(Fighter fighter) {
        return Long.valueOf(fighter.getAttackSequence()).equals(resolved.get(fighter))
                ? null : fighter.getAttackHitbox();
    }

    /**
     * Consomme le coup engagé d'un combattant : il ne pourra plus toucher ni parer.
     *
     * @param fighter personnage dont le coup engagé est consommé ; ne bloque pas un futur coup
     */
    private void consume(Fighter fighter) {
        if (fighter.isAttacking()) resolved.put(fighter, fighter.getAttackSequence());
    }

    /**
     * Applique seulement la matrice : le chevauchement géométrique est vérifié séparément.
     * L'ordre donne la priorité aux postures transitoires plutôt qu'au booléen accroupi résiduel.
     * Une future glissade pourra ajouter sa règle ici sans changer la résolution simultanée.
     *
     * @param height hauteur non nulle d'un coup actif
     * @param defender personnage dont on lit la posture réelle
     * @return {@code true} si cette hauteur peut toucher cet état selon le GDD
     */
    private boolean canHit(AttackHeight height, Fighter defender) {
        if (defender.isRolling()) return height == AttackHeight.LOW;
        if (!defender.isOnGround()) return height != AttackHeight.LOW;
        return !defender.isCrouching() || height != AttackHeight.HIGH;
    }
}
