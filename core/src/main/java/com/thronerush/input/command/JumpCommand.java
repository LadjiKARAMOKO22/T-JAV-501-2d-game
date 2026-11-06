package com.thronerush.input.command;
import com.thronerush.model.Knight;

public class JumpCommand implements Command {
    @Override
    public void execute(Knight knight) {
        knight.jump();
    }
  
}
