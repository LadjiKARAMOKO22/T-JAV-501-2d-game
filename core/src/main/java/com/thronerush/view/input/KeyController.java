package com.thronerush.view.input;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.thronerush.input.Controller;
import com.thronerush.input.command.Command;
import com.thronerush.input.command.CrouchCommand;
import com.thronerush.input.command.JumpCommand;
import com.thronerush.input.command.MoveCommand;
import com.thronerush.input.command.RollCommand;

/** Lit le clavier à chaque image et le traduit en commandes. */
public class KeyController implements Controller {
    private final int leftKey;
    private final int rightKey;
    private final int crouchKey;
    private final int rollKey;
    private final int jumpKey;

    /**
     * @param leftKey  touche pour aller à gauche (constante de {@link com.badlogic.gdx.Input.Keys})
     * @param rightKey touche pour aller à droite
     * @param crouchKey touche pour s'accroupir
     * @param rollKey touche pour roulade
     * @param jumpKey touche pour sauter
     */
    public KeyController(int leftKey, int rightKey, int crouchKey, int rollKey, int jumpKey) {
        this.leftKey = leftKey;
        this.rightKey = rightKey;
        this.crouchKey = crouchKey;
        this.rollKey = rollKey;
        this.jumpKey = jumpKey;
    }

    @Override
    public List<Command> poll() {
        List<Command> commands = new ArrayList<>();
        int direction = 0;
        if (Gdx.input.isKeyPressed(leftKey)) direction -= 1;
        if (Gdx.input.isKeyPressed(rightKey)) direction += 1;
        if (Gdx.input.isKeyJustPressed(rollKey)) {
            commands.add(new RollCommand());
        }
        if (Gdx.input.isKeyJustPressed(jumpKey)) {
            commands.add(new JumpCommand());
        }
        commands.add(new MoveCommand(direction));
        commands.add(new CrouchCommand(Gdx.input.isKeyPressed(crouchKey)));
        return commands;
    }
}
