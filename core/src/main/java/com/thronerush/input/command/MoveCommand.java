package com.thronerush.input.command;

import com.thronerush.model.Fighter;

/** Fait courir le combattant à gauche, à droite, ou l'arrête. */
public class MoveCommand implements Command {
    private final int direction;

    /** @param direction -1 pour la gauche, 0 pour s'arrêter, +1 pour la droite */
    public MoveCommand(int direction) {
        this.direction = direction;
    }

    @Override
    public void execute(Fighter fighter) {
        fighter.move(direction);
    }

    public int getDirection() {
        return direction;
    }
}
