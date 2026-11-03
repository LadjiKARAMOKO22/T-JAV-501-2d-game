package com.thronerush.view.render;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;

/** Dessine un chevalier animé à partir d'une planche de sprites FreeKnight. */
public class KnightRenderer implements Disposable {
    private static final int FRAME_WIDTH = 120;
    private static final int FRAME_HEIGHT = 80;
    private static final float FRAME_DURATION = 0.1f;

    private final Texture idleSheet;
    private final Animation<TextureRegion> idle;
    private float stateTime;

    /** @param colour dossier de couleur : "colour1" pour J1, "colour2" pour J2 */
    public KnightRenderer(String colour) {
        idleSheet = new Texture("characters/knight/" + colour + "/_Idle.png");
        TextureRegion[] frames = TextureRegion.split(idleSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        idle = new Animation<>(FRAME_DURATION, frames);
        idle.setPlayMode(Animation.PlayMode.LOOP);
    }

    /**
     * Dessine le chevalier, pieds posés sur (feetX, feetY).
     * Les pieds sont en bas de l'image, au centre horizontalement.
     */
    public void render(SpriteBatch batch, float delta, float feetX, float feetY) {
        stateTime += delta;
        TextureRegion frame = idle.getKeyFrame(stateTime);
        batch.draw(frame, feetX - FRAME_WIDTH / 2f, feetY);
    }

    @Override
    public void dispose() {
        idleSheet.dispose();
    }
}
