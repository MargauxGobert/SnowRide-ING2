package modele;

/** Représente le niveau d'affluence temps réel d'un tronçon et son coefficient multiplicateur. */

public enum IndiceAffluence {
    FAIBLE(1.0),
    MOYEN(1.25),
    FORT(2.0);

    private final double coefficient;

    IndiceAffluence(double coefficient) {
        this.coefficient = coefficient;
    }

    /**
     * Retourne le coefficient appliqué au temps de parcours.
     * @return coefficient multiplicateur (1.0, 1.25 ou 2.0)
     */
    public double getCoefficient() {
        return coefficient;
    }
}