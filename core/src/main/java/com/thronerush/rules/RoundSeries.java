package com.thronerush.rules;

import com.thronerush.model.PlayerId;

/**
 * Série de manches au meilleur de N : chaque manche est un {@link Match} complet (le premier sur son trône),
 * et le premier joueur à remporter la majorité des manches gagne la partie. Java pur, sans LibGDX.
 */
public final class RoundSeries {
    /** Nombre de manches de la série, impair. */
    private final int rounds;
    /** Manches gagnées, indexées par l'identité du joueur. */
    private final int[] wins = new int[PlayerId.values().length];
    /** Vainqueur de la série, ou {@code null} tant qu'elle continue. */
    private PlayerId champion;

    /**
     * Commence une série sans manche jouée.
     *
     * @param rounds nombre de manches, impair et positif (1, 3, 5...)
     * @throws IllegalArgumentException si le nombre est pair ou inférieur à 1
     */
    public RoundSeries(int rounds) {
        if (rounds < 1 || rounds % 2 == 0) {
            throw new IllegalArgumentException("nombre de manches impair et positif attendu : " + rounds);
        }
        this.rounds = rounds;
    }

    /**
     * Nombre de manches à gagner pour remporter une série.
     *
     * @param rounds nombre de manches de la série
     * @return manches à gagner pour remporter une série de {@code rounds} manches
     */
    public static int winsNeeded(int rounds) {
        return rounds / 2 + 1;
    }

    /**
     * Enregistre le vainqueur de la manche qui vient de se terminer.
     *
     * @param winner vainqueur de la manche
     * @throws IllegalArgumentException si {@code winner} vaut {@code null}
     * @throws IllegalStateException si la série est déjà terminée
     */
    public void recordWin(PlayerId winner) {
        if (winner == null) {
            throw new IllegalArgumentException("winner ne peut pas être null");
        }
        if (isOver()) {
            throw new IllegalStateException("la série est déjà terminée");
        }
        wins[winner.ordinal()]++;
        if (wins[winner.ordinal()] == winsNeeded()) {
            champion = winner;
        }
    }

    /** {@return nombre de manches de la série} */
    public int getRounds() {
        return rounds;
    }

    /** {@return manches à gagner pour remporter cette série} */
    public int winsNeeded() {
        return winsNeeded(rounds);
    }

    /**
     * Nombre de manches gagnées par un joueur.
     *
     * @param player joueur interrogé
     * @return ses manches gagnées depuis le début de la série
     */
    public int getWins(PlayerId player) {
        return wins[player.ordinal()];
    }

    /** {@return numéro de la manche en cours, à partir de 1} */
    public int getCurrentRound() {
        return wins[PlayerId.P1.ordinal()] + wins[PlayerId.P2.ordinal()] + 1;
    }

    /** {@return true dès qu'un joueur a gagné la majorité des manches} */
    public boolean isOver() {
        return champion != null;
    }

    /** {@return le vainqueur de la série, ou null tant qu'elle continue} */
    public PlayerId getChampion() {
        return champion;
    }
}
