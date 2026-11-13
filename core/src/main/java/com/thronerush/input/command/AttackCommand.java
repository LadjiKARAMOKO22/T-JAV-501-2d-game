package com.thronerush.input.command;

import java.util.Objects;
import com.thronerush.model.AttackHeight;
import com.thronerush.model.Fighter;

/**
 * Transporte l'intention du contrôleur vers le combattant (pattern Command).
 * Le modèle décide si son état permet le coup ; la commande ne connaît pas le rendu.
 */
public class AttackCommand implements Command {
    private final AttackHeight height;

    /** @param height hauteur obligatoire pour choisir les timings métier. */
    public AttackCommand(AttackHeight height) {
        this.height = Objects.requireNonNull(height, "hauteur d'attaque obligatoire");
    }

    /** Demande le coup au modèle sans lire le clavier ni piloter l'animation. */
    @Override
    public void execute(Fighter fighter) { fighter.attack(height); }
}
