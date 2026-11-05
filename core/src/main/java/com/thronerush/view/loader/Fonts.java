package com.thronerush.view.loader;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.utils.Disposable;

/**
 * Génère les polices pixel du jeu avec l'extension FreeType, une seule fois au lancement.
 * Les tailles sont des multiples de 8 pour que la police « Press Start 2P » reste nette.
 */
public class Fonts implements Disposable {
    private static final String FONT_PATH = "fonts/PressStart2P-Regular.ttf";
    private static final Color SHADOW = new Color(0f, 0f, 0f, 0.75f);

    private final BitmapFont small;
    private final BitmapFont medium;
    private final BitmapFont large;
    private final BitmapFont title;

    public Fonts() {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(Gdx.files.internal(FONT_PATH));
        try {
            small = generate(generator, 8, 1);
            medium = generate(generator, 16, 1);
            large = generate(generator, 24, 2);
            title = generate(generator, 32, 2);
        } finally {
            // Les BitmapFont générées gardent leurs propres textures : le générateur n'est plus utile.
            generator.dispose();
        }
    }

    private static BitmapFont generate(FreeTypeFontGenerator generator, int size, int shadowOffset) {
        FreeTypeFontParameter parameter = new FreeTypeFontParameter();
        parameter.size = size;
        parameter.mono = true;                       // pas d'anticrénelage : pixels nets
        parameter.minFilter = Texture.TextureFilter.Nearest;
        parameter.magFilter = Texture.TextureFilter.Nearest;
        parameter.shadowOffsetX = shadowOffset;
        parameter.shadowOffsetY = shadowOffset;
        parameter.shadowColor = SHADOW;
        parameter.characters = FreeTypeFontGenerator.DEFAULT_CHARS; // inclut les accents (Latin-1)
        BitmapFont font = generator.generateFont(parameter);
        font.setUseIntegerPositions(true);
        return font;
    }

    /** Police 8 px : indications, HUD. */
    public BitmapFont small() {
        return small;
    }

    /** Police 16 px : entrées de menu. */
    public BitmapFont medium() {
        return medium;
    }

    /** Police 24 px : titres d'écran, « PAUSE ». */
    public BitmapFont large() {
        return large;
    }

    /** Police 32 px : titre du jeu, « FIGHT ». */
    public BitmapFont title() {
        return title;
    }

    @Override
    public void dispose() {
        small.dispose();
        medium.dispose();
        large.dispose();
        title.dispose();
    }
}
