package com.thronerush.view.ui;

import com.thronerush.model.FighterClass;

/**
 * Textes affichés pour une classe de combattant dans l'écran de choix.
 * Ils appartiennent à la vue : le modèle ne connaît que les stats et l'identifiant de la classe.
 *
 * @param title nom affiché
 * @param strength point fort, affiché sous le personnage
 * @param weakness point faible, affiché sous le point fort
 */
public record FighterLabel(String title, String strength, String weakness) {

    /**
     * Le {@code switch} n'a pas de {@code default} : une classe ajoutée à {@link FighterClass} sans texte
     * ici ne compile pas. Le compilateur rappelle donc la seconde ligne à écrire.
     *
     * @param type classe de combattant
     * @return ses textes d'écran
     */
    public static FighterLabel of(FighterClass type) {
        return switch (type) {
            case KNIGHT -> new FighterLabel("CHEVALIER", "+ COUPS RAPIDES", "- PORTEE COURTE");
            case SPEARMAN -> new FighterLabel("LANCIER", "+ LONGUE PORTEE", "- COUPS LENTS");
        };
    }
}
