package com.thronerush.view.render;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import com.thronerush.config.GameConfig;
import com.thronerush.model.Knight;

/** Dessine un chevalier animé à partir d'une planche de sprites FreeKnight. */
public class KnightRenderer implements Disposable {
    private static final int FRAME_WIDTH = 120;
    private static final int FRAME_HEIGHT = 80;
    private static final float FRAME_DURATION = 0.1f;

    private final Texture idleSheet;
    private final Texture runSheet;
    private final Texture crouchSheet;
    private final Texture rollSheet;
    private final Texture jumpSheet;
    private final Texture fallSheet;


    private final Animation<TextureRegion> idle;
    private final Animation<TextureRegion> run;
    private final Animation<TextureRegion> crouch;
    private final Animation<TextureRegion> roll;
    private final Animation<TextureRegion> jump;
    private final Animation<TextureRegion> fall;
    /** Animation jouée à l'image précédente, pour détecter un changement. */
    private Animation<TextureRegion> currentAnimation;
    private float stateTime;

    /** @param colour dossier de couleur : "colour1" pour J1, "colour2" pour J2 */
    public KnightRenderer(String colour) {
        idleSheet = new Texture("characters/knight/" + colour + "/_Idle.png");
        TextureRegion[] frames = TextureRegion.split(idleSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        idle = new Animation<>(FRAME_DURATION, frames);
        idle.setPlayMode(Animation.PlayMode.LOOP);

        runSheet = new Texture("characters/knight/" + colour + "/_Run.png");
        TextureRegion[] runFrames = TextureRegion.split(runSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        run = new Animation<>(FRAME_DURATION, runFrames);
        run.setPlayMode(Animation.PlayMode.LOOP);

        crouchSheet = new Texture("characters/knight/" + colour + "/_CrouchFull.png");
        TextureRegion[] crouchFrames = TextureRegion.split(crouchSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        crouch = new Animation<>(FRAME_DURATION, crouchFrames);
        crouch.setPlayMode(Animation.PlayMode.NORMAL);

        rollSheet = new Texture("characters/knight/" + colour + "/_Roll.png");
        TextureRegion[] rollFrames = TextureRegion.split(rollSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        roll = new Animation<>(GameConfig.ROLL_DURATION / rollFrames.length, rollFrames);
        roll.setPlayMode(Animation.PlayMode.NORMAL);

        jumpSheet = new Texture("characters/knight/" + colour + "/_Jump.png");
        TextureRegion[] jumpFrames = TextureRegion.split(jumpSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        jump = new Animation<>(FRAME_DURATION, jumpFrames);
        jump.setPlayMode(Animation.PlayMode.NORMAL);

        fallSheet = new Texture("characters/knight/" + colour + "/_JumpFallInbetween.png");
        TextureRegion[] fallFrames = TextureRegion.split(fallSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        fall = new Animation<>(FRAME_DURATION, fallFrames);
        fall.setPlayMode(Animation.PlayMode.NORMAL);

    }

    /**
     * Dessine le chevalier, pieds posés sur sa position (bas de l'image, centre horizontal).
     * Choisit l'animation selon son mouvement et le retourne s'il regarde à gauche.
     */
    public void draw(SpriteBatch batch, float delta, Knight knight) {
        Animation<TextureRegion> animation;
        if (knight.isRolling()) {
            animation = roll;
        } 
        else if (knight.isRising()) {
            animation = jump;
        }
        else if (knight.isFalling()) {
            animation = fall;
        }
        else if (knight.isCrouching()) {
            animation = crouch;
        } else if (knight.isMoving()) {
            animation = run;
        } else {
            animation = idle;
        }

        if (animation != currentAnimation) {
            // Nouvelle animation : on la démarre à sa première image.
            currentAnimation = animation;
            stateTime = 0f;
        }
        stateTime += delta;
        TextureRegion frame = animation.getKeyFrame(stateTime);

        if (knight.isFacingRight()) {
            batch.draw(frame, knight.getX() - FRAME_WIDTH / 2f, knight.getY(), FRAME_WIDTH, FRAME_HEIGHT);
        } else {
            // Largeur négative : l'image est dessinée en miroir, vers la gauche depuis x.
            batch.draw(frame, knight.getX() + FRAME_WIDTH / 2f, knight.getY(), -FRAME_WIDTH, FRAME_HEIGHT);
        }
    }

    @Override
    public void dispose() {
        idleSheet.dispose();
        runSheet.dispose();
        crouchSheet.dispose();
        rollSheet.dispose();
    }
}
