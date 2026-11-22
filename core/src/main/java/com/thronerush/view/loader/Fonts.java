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
    /** Police pixel embarquée, relative au dossier assets. */
    private static final String FONT_PATH = "fonts/PressStart2P-Regular.ttf";
    /** Couleur de l'ombre portée des textes. */
    private static final Color SHADOW = new Color(0f, 0f, 0f, 0.75f);

    /** Police 8 px. */
    private final BitmapFont small;
    /** Police 16 px. */
    private final BitmapFont medium;
    /** Police 24 px. */
    private final BitmapFont large;
    /** Police 32 px. */
    private final BitmapFont title;

    /** Génère les quatre tailles de police ; à appeler une fois le contexte OpenGL prêt. */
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

    /**
     * Génère une taille de police nette, sans anticrénelage.
     *
     * @param generator générateur FreeType de la police
     * @param size taille en pixels, multiple de 8
     * @param shadowOffset décalage de l'ombre, en pixels
     * @return police prête à l'emploi
     */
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

    /** {@return police 8 px : indications, HUD} */
    public BitmapFont small() {
        return small;
    }

    /** {@return police 16 px : entrées de menu} */
    public BitmapFont medium() {
        return medium;
    }

    /** {@return police 24 px : titres d'écran, « PAUSE »} */
    public BitmapFont large() {
        return large;
    }

    /** {@return police 32 px : titre du jeu, « FIGHT »} */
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
