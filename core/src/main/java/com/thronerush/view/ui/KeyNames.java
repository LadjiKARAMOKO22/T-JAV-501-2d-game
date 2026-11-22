package com.thronerush.view.ui;

import java.util.Locale;
import java.util.Map;

import com.badlogic.gdx.Input.Keys;

/**
 * Nom affiché d'une touche, tel qu'imprimé sur un clavier AZERTY.
 * Les codes LibGDX suivent la position QWERTY : sans traduction, la touche Q s'afficherait « A ».
 */
public final class KeyNames {
    /** Touches dont le nom AZERTY diffère du nom LibGDX, ou qui reçoivent un nom français. */
    private static final Map<Integer, String> NAMES = Map.ofEntries(
            Map.entry(Keys.A, "Q"), Map.entry(Keys.Q, "A"),
            Map.entry(Keys.W, "Z"), Map.entry(Keys.Z, "W"),
            Map.entry(Keys.SEMICOLON, "M"), Map.entry(Keys.M, ","),
            Map.entry(Keys.LEFT, "GAUCHE"), Map.entry(Keys.RIGHT, "DROITE"),
            Map.entry(Keys.UP, "HAUT"), Map.entry(Keys.DOWN, "BAS"),
            Map.entry(Keys.SPACE, "ESPACE"), Map.entry(Keys.ENTER, "ENTREE"),
            Map.entry(Keys.SHIFT_LEFT, "MAJ G"), Map.entry(Keys.SHIFT_RIGHT, "MAJ D"),
            Map.entry(Keys.CONTROL_LEFT, "CTRL G"), Map.entry(Keys.CONTROL_RIGHT, "CTRL D"));

    /** Classe utilitaire : aucune instance. */
    private KeyNames() {
    }

    /**
     * Nom d'une touche à afficher dans les menus.
     *
     * @param key code de touche LibGDX
     * @return nom AZERTY ou français s'il est connu, sinon le nom LibGDX en majuscules, ou « ? »
     */
    public static String of(int key) {
        String name = NAMES.get(key);
        if (name != null) {
            return name;
        }
        String libgdxName = Keys.toString(key);
        return libgdxName == null ? "?" : libgdxName.toUpperCase(Locale.ROOT);
    }
}
