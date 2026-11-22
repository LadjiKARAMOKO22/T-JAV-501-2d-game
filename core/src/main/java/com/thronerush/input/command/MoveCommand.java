package com.thronerush.input.command;

import com.thronerush.model.Fighter;

/** Fait courir le combattant à gauche, à droite, ou l'arrête. */
public class MoveCommand implements Command {
    /** Sens de la course : -1 pour la gauche, 0 pour s'arrêter, +1 pour la droite. */
    private final int direction;

    /**
     * Crée une demande de course ou d'arrêt.
     *
     * @param direction -1 pour la gauche, 0 pour s'arrêter, +1 pour la droite
     */
    public MoveCommand(int direction) {
        this.direction = direction;
    }

    /** Transmet le sens de course au modèle. */
    @Override
    public void execute(Fighter fighter) {
        fighter.move(direction);
    }

    /** {@return -1 pour la gauche, 0 pour s'arrêter, +1 pour la droite} */
    public int getDirection() {
        return direction;
    }
}
