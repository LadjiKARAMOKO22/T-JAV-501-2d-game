package com.thronerush.input.command;
import com.thronerush.model.Fighter;

/** Fait sauter le combattant (pattern Command). */
public class JumpCommand implements Command {
    /** Crée une demande de saut ; la commande ne porte aucun paramètre. */
    public JumpCommand() {
    }

    /** Demande un saut au modèle, qui l'ignore si le combattant n'est pas au sol. */
    @Override
    public void execute(Fighter fighter) {
        fighter.jump();
    }
}
