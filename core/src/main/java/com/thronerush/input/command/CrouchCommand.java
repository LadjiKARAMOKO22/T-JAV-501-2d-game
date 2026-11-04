package com.thronerush.input.command;
import com.thronerush.model.Knight;

public class CrouchCommand implements Command {
    private final boolean down;

    /** @param down true pour s'accroupir, false pour se redresser */
    public CrouchCommand(boolean down) {
        this.down = down;
    }

    @Override
    public void execute(Knight knight) {
        knight.crouch(down);
    }

    public boolean isDown() {
        return down;
    }
}
