package com.thronerush.view.screen;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Disposable;
import com.thronerush.model.FighterClass;
import com.thronerush.model.PlayerId;
import com.thronerush.rules.MatchSetup;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.input.Action;
import com.thronerush.view.input.KeyBindings;
import com.thronerush.view.render.SpriteSheetRenderer;
import com.thronerush.view.ui.FighterLabel;
import com.thronerush.view.ui.KeyNames;
import com.thronerush.view.ui.MenuList;
import com.thronerush.view.ui.Palette;
import com.thronerush.view.ui.UiText;

/**
 * Avant-match, étape 2 : sélection des combattants à la manière des jeux de combat.
 * <ul>
 *   <li>Chaque joueur voit son combattant en grand de son côté, face à l'adversaire.</li>
 *   <li>Au centre, une grille de portraits ; les curseurs 1P (or) et 2P (bleu) s'y déplacent.</li>
 *   <li>Gauche/droite du joueur : déplacer son curseur. Son attaque : verrouiller (le combattant frappe),
 *       ou déverrouiller. Quand les deux sont prêts, on passe au choix de la map.</li>
 *   <li>Échap : retour au choix des manches.</li>
 * </ul>
 */
public class FighterSelectScreen extends MenuScreen {
    private static final FighterClass[] CLASSES = FighterClass.values();

    /** Combattants en grand : échelle entière pour garder des pixels nets. */
    private static final float SPRITE_SCALE = 3f;
    private static final float SPRITE_W = SpriteSheetRenderer.FRAME_WIDTH * SPRITE_SCALE;
    private static final float SPRITE_H = SpriteSheetRenderer.FRAME_HEIGHT * SPRITE_SCALE;
    /** Distance entre le centre de l'écran et l'axe de chaque combattant. */
    private static final float COLUMN_OFFSET = 170f;
    private static final float FEET_Y = 124f;

    /** Grille de portraits, centrée sous le « VS ». */
    private static final float CELL = 48f;
    private static final float CELL_GAP = 10f;
    private static final float GRID_Y = 118f;
    private static final float CURSOR_THICKNESS = 2f;
    /** Portrait : tête et torse découpés dans la première image de repos (24 px, affichés à l'échelle 2). */
    private static final int PORTRAIT_X = 48;
    private static final int PORTRAIT_Y = 40;
    private static final int PORTRAIT_SIZE = 24;

    private static final float BLINK_PERIOD = 0.5f;
    /** Pause après le double verrouillage, le temps de voir les deux combattants frapper. */
    private static final float START_DELAY = 0.9f;

    private final MatchSetup setup;
    private final Map<PlayerId, Slot> slots = new EnumMap<>(PlayerId.class);
    private float bothReadyTime;
    private boolean nextRequested;

    public FighterSelectScreen(ThroneRushGame game) {
        super(game, "CHOISISSEZ VOTRE COMBATTANT");
        this.setup = game.getSetup();
    }

    @Override
    public void show() {
        slots.put(PlayerId.P1, new Slot(PlayerId.P1, CENTER_X - COLUMN_OFFSET));
        slots.put(PlayerId.P2, new Slot(PlayerId.P2, CENTER_X + COLUMN_OFFSET));
        bothReadyTime = 0f;
        nextRequested = false;
        super.show();
    }

    /** Pas de liste : chaque joueur pilote son propre curseur. */
    @Override
    protected MenuList createMenu() {
        return new MenuList(fonts.medium(), CENTER_X, 0f, 0f);
    }

    @Override
    protected BitmapFont titleFont() {
        return fonts.medium();
    }

    @Override
    protected float titleTop() {
        return HEIGHT - 16f;
    }

    @Override
    protected void onBack() {
        game.chooseRounds();
    }

    @Override
    public void render(float delta) {
        boolean allReady = true;
        for (Slot slot : slots.values()) {
            slot.update(delta, game.getKeyBindings());
            allReady &= slot.ready;
        }
        bothReadyTime = allReady ? bothReadyTime + delta : 0f;
        if (bothReadyTime >= START_DELAY && !nextRequested) {
            nextRequested = true;
            game.chooseMap();
        }
        super.render(delta);
    }

    private static float cellX(int index) {
        float gridWidth = CLASSES.length * CELL + (CLASSES.length - 1) * CELL_GAP;
        return CENTER_X - gridWidth / 2f + index * (CELL + CELL_GAP);
    }

    @Override
    protected void drawUnderlay(float delta) {
        ShapeRenderer shapes = game.getShapes();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < CLASSES.length; i++) {
            shapes.setColor(Palette.TEXT_DIM);
            shapes.rect(cellX(i) - 1f, GRID_Y - 1f, CELL + 2f, CELL + 2f);
            shapes.setColor(Palette.SCREEN_EMPTY);
            shapes.rect(cellX(i), GRID_Y, CELL, CELL);
        }
        for (Slot slot : slots.values()) slot.drawShapes(shapes);
        shapes.end();
    }

    @Override
    protected void drawContent(SpriteBatch batch, float time) {
        // Les portraits de la grille sont ceux de J1 : une seule série de planches par couleur est chargée.
        Slot reference = slots.get(PlayerId.P1);
        for (int i = 0; i < CLASSES.length; i++) {
            batch.draw(reference.sprites.get(i).portrait, cellX(i), GRID_Y, CELL, CELL);
        }
        for (Slot slot : slots.values()) slot.draw(batch, time);
        UiText.drawCentered(batch, fonts.title(), "VS", Palette.TEXT, CENTER_X, 236f);
        UiText.drawCentered(batch, fonts.small(), "ECHAP : RETOUR", Palette.TEXT_DIM, CENTER_X, 10f);
    }

    @Override
    public void dispose() {
        for (Slot slot : slots.values()) slot.dispose();
        slots.clear();
    }

    /** Côté d'un joueur : son curseur dans la grille, son verrouillage et son combattant en grand. */
    private final class Slot implements Disposable {
        private final PlayerId player;
        private final float centerX;
        private final Color color;
        /** Planches de chaque classe dans la couleur du joueur, dans l'ordre de {@link #CLASSES}. */
        private final List<ClassSprites> sprites = new ArrayList<>();
        /** Aide sur deux lignes, avec les touches réellement configurées. */
        private final String moveHint;
        private final String readyHint;
        private int index;
        private boolean ready;
        /** Temps depuis le verrouillage, pour jouer le coup une fois. */
        private float readyTime;
        private float time;

        private Slot(PlayerId player, float centerX) {
            this.player = player;
            this.centerX = centerX;
            this.color = Palette.of(player);
            this.index = setup.getFighter(player).ordinal();
            for (FighterClass type : CLASSES) sprites.add(new ClassSprites(type, player));
            KeyBindings keys = game.getKeyBindings();
            moveHint = KeyNames.of(keys.keyOf(player, Action.LEFT)) + "/"
                    + KeyNames.of(keys.keyOf(player, Action.RIGHT)) + " : CHOISIR";
            readyHint = KeyNames.of(keys.keyOf(player, Action.ATTACK_MID)) + " : PRET";
        }

        private void update(float delta, KeyBindings keys) {
            time += delta;
            readyTime += delta;
            if (Gdx.input.isKeyJustPressed(keys.keyOf(player, Action.ATTACK_MID))) {
                ready = !ready;
                readyTime = 0f;
                if (ready) setup.setFighter(player, CLASSES[index]);
            } else if (!ready && Gdx.input.isKeyJustPressed(keys.keyOf(player, Action.LEFT))) {
                index = (index - 1 + CLASSES.length) % CLASSES.length;
            } else if (!ready && Gdx.input.isKeyJustPressed(keys.keyOf(player, Action.RIGHT))) {
                index = (index + 1) % CLASSES.length;
            }
        }

        /** Ombre au sol sous le combattant et curseur dans la grille (fixe une fois prêt, clignotant sinon). */
        private void drawShapes(ShapeRenderer shapes) {
            shapes.setColor(0f, 0f, 0f, 0.45f);
            shapes.ellipse(centerX - 42f, FEET_Y - 6f, 84f, 12f);

            if (!ready && time % BLINK_PERIOD > BLINK_PERIOD * 0.7f) return;
            // Les deux curseurs peuvent viser la même case : celui de J2 passe autour de celui de J1.
            float margin = player == PlayerId.P1 ? 3f : 3f + CURSOR_THICKNESS + 1f;
            float x = cellX(index) - margin;
            float y = GRID_Y - margin;
            float size = CELL + 2f * margin;
            float t = CURSOR_THICKNESS;
            shapes.setColor(color);
            shapes.rect(x, y, size, t);
            shapes.rect(x, y + size - t, size, t);
            shapes.rect(x, y, t, size);
            shapes.rect(x + size - t, y, t, size);
        }

        private void draw(SpriteBatch batch, float screenTime) {
            FighterClass type = CLASSES[index];
            ClassSprites current = sprites.get(index);

            // Combattant en grand, tourné vers l'adversaire ; au verrouillage, il frappe une fois.
            TextureRegion frame = ready && !current.attack.isAnimationFinished(readyTime)
                    ? current.attack.getKeyFrame(readyTime)
                    : current.idle.getKeyFrame(screenTime);
            boolean facingRight = player.getGoalDirection() > 0;
            float x = centerX - SPRITE_W / 2f;
            batch.draw(frame, facingRight ? x : x + SPRITE_W, FEET_Y, facingRight ? SPRITE_W : -SPRITE_W, SPRITE_H);

            UiText.drawCentered(batch, fonts.medium(), player.getNumber() + "P", color, centerX, HEIGHT - 48f);
            if (ready) UiText.drawCentered(batch, fonts.large(), "PRET !", Palette.HIGHLIGHT, centerX, HEIGHT - 70f);

            // Repère « 1P » ou « 2P » au-dessus de la case visée, à gauche pour J1, à droite pour J2.
            float tagX = player == PlayerId.P1 ? cellX(index) + 8f : cellX(index) + CELL - 8f;
            UiText.drawCentered(batch, fonts.small(), player.getNumber() + "P", color, tagX, GRID_Y + CELL + 18f);

            FighterLabel label = FighterLabel.of(type);
            UiText.drawCentered(batch, fonts.large(), label.title(), color, centerX, FEET_Y - 14f);
            UiText.drawCentered(batch, fonts.small(), label.strength(), Palette.POSITIVE, centerX, FEET_Y - 48f);
            UiText.drawCentered(batch, fonts.small(), label.weakness(), Palette.NEGATIVE, centerX, FEET_Y - 62f);
            UiText.drawCentered(batch, fonts.small(), moveHint, Palette.TEXT_DIM, centerX, 38f);
            UiText.drawCentered(batch, fonts.small(), readyHint, Palette.TEXT_DIM, centerX, 26f);
        }

        @Override
        public void dispose() {
            for (ClassSprites s : sprites) s.dispose();
        }
    }

    /** Planches d'une classe dans la couleur d'un joueur : repos en boucle, coup de verrouillage, portrait. */
    private static final class ClassSprites implements Disposable {
        private final Texture idleSheet;
        private final Texture attackSheet;
        private final Animation<TextureRegion> idle;
        private final Animation<TextureRegion> attack;
        private final TextureRegion portrait;

        private ClassSprites(FighterClass type, PlayerId player) {
            String folder = SpriteSheetRenderer.folderOf(type, player);
            idleSheet = new Texture(folder + "_Idle.png");
            attackSheet = new Texture(folder + "_AttackNoMovement.png");
            idle = new Animation<>(SpriteSheetRenderer.FRAME_DURATION, split(idleSheet));
            idle.setPlayMode(Animation.PlayMode.LOOP);
            attack = new Animation<>(SpriteSheetRenderer.FRAME_DURATION, split(attackSheet));
            portrait = new TextureRegion(idleSheet, PORTRAIT_X, PORTRAIT_Y, PORTRAIT_SIZE, PORTRAIT_SIZE);
        }

        private static TextureRegion[] split(Texture sheet) {
            return TextureRegion.split(sheet, SpriteSheetRenderer.FRAME_WIDTH, SpriteSheetRenderer.FRAME_HEIGHT)[0];
        }

        @Override
        public void dispose() {
            idleSheet.dispose();
            attackSheet.dispose();
        }
    }
}
