package com.thronerush.input.command;
import com.thronerush.model.Fighter;

public class JumpCommand implements Command {
    @Override
    public void execute(Fighter fighter) {
        fighter.jump();
    }
  
}
