package com.thronerush.input.command;

import com.thronerush.model.Knight;

/** Lance une roulade dans le sens du regard. */
public class RollCommand implements Command {
    @Override
    public void execute(Knight knight) {
        knight.roll();
    }
}
