package com.thronerush.model;

/**
 * Rectangle immuable en coordonnées de jeu (origine en bas à gauche), sans LibGDX.
 * Un Fighter expose ces valeurs au debug et au futur combat, sans leur donner de responsabilité graphique.
 * Une boîte de largeur ou hauteur nulle est vide ; les dimensions négatives ne sont pas admises.
 *
 * @param x bord gauche, en coordonnées de jeu
 * @param y bord bas, en coordonnées de jeu
 * @param width largeur, positive ou nulle
 * @param height hauteur, positive ou nulle
 */
public record Box(float x, float y, float width, float height) {
    /** Refuse les valeurs non finies pour garder les comparaisons géométriques prévisibles. */
    public Box {
        if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(width)
                || !Float.isFinite(height) || width < 0f || height < 0f) {
            throw new IllegalArgumentException("Rectangle non fini ou dimensions négatives");
        }
    }

    /**
     * Teste le chevauchement strict de deux rectangles.
     *
     * @param other autre rectangle, éventuellement placé à des coordonnées négatives
     * @return {@code true} uniquement si l'intersection possède une largeur ET une hauteur positives.
     * Les bords ou coins simplement en contact ne constituent pas un chevauchement.
     */
    public boolean overlaps(Box other) {
        return width > 0f && height > 0f && other.width > 0f && other.height > 0f
                && x < other.x + other.width && x + width > other.x
                && y < other.y + other.height && y + height > other.y;
    }

    /**
     * Teste le recouvrement sur l'axe X seul, quelle que soit la hauteur des deux rectangles.
     *
     * @param other autre rectangle
     * @return {@code true} si les deux rectangles se recouvrent sur l'axe X
     */
    public boolean overlapsHorizontally(Box other) {
        return x < other.x + other.width && x + width > other.x;
    }

    /** {@return bord droit, soit x + largeur} */
    public float right() {
        return x + width;
    }

    /** {@return bord haut, soit y + hauteur} */
    public float top() {
        return y + height;
    }

    /**
     * Place un rectangle local au point d'ancrage du personnage.
     * À gauche, [x, x+largeur] devient [-x-largeur, -x] : soustraire la largeur
     * est indispensable pour refléter toute la boîte, et pas seulement son coin gauche.
     *
     * @param anchorX axe horizontal autour duquel le sprite est retourné
     * @param anchorY bas de la cellule du sprite, dans les coordonnées réelles du modèle
     * @param facingRight orientation du combattant
     * @return nouvelle boîte en coordonnées du monde ; la boîte locale reste intacte
     */
    public Box at(float anchorX, float anchorY, boolean facingRight) {
        return new Box(anchorX + (facingRight ? x : -x - width), anchorY + y, width, height);
    }
}
