package com.thronerush.rules;

import com.thronerush.model.AttackHeight;
import com.thronerush.model.PlayerId;

/**
 * Décision immuable du resolver, utilisable par l'écran puis par de futurs événements de mort.
 * Pour HIT, attacker/defender identifient les rôles ; pour PARRY, les deux sont concernés.
 * Les hauteurs gardent la trace du coup même si la parade annule ensuite les attaques.
 * NONE et EVADED n'ont pas de vainqueur ; EVADED signifie un chevauchement interdit par la matrice.
 * @param type nature de la décision
 * @param attacker auteur d'un coup valide, sinon null
 * @param defender cible d'un coup valide, sinon null
 * @param firstHeight hauteur de J1 au moment de la décision, éventuellement null
 * @param secondHeight hauteur de J2 au moment de la décision, éventuellement null
 */
public record CombatResult(Type type, PlayerId attacker, PlayerId defender,
                           AttackHeight firstHeight, AttackHeight secondHeight) {
    /** Issues logiques ; aucune ne modifie directement le match ou le rendu. */
    public enum Type { NONE, EVADED, HIT, PARRY }
}
