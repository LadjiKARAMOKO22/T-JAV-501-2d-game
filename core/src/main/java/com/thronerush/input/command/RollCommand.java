package com.thronerush.input.command;

import com.thronerush.model.Fighter;

/** Lance une roulade dans le sens du regard. */
public class RollCommand implements Command {
    /** Crée une demande de roulade ; la commande ne porte aucun paramètre. */
    public RollCommand() {
    }

    /** Demande une roulade au modèle, qui décide si l'état du combattant la permet. */
    @Override
    public void execute(Fighter fighter) {
        fighter.roll();
    }
}
