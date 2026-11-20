package com.thronerush.input.command;

import com.thronerush.model.Fighter;

/** Lance une roulade dans le sens du regard. */
public class RollCommand implements Command {
    @Override
    public void execute(Fighter fighter) {
        fighter.roll();
    }
}
