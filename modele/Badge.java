package modele;

/**
 * Représente une récompense (badge) débloquée par un skieur via ses performances.
 */
public class Badge {
    private String titre;
    private String conditionObtention;

    public Badge(String titre, String conditionObtention) {
        this.titre = titre;
        this.conditionObtention = conditionObtention;
    }

    public String getTitre() {
        return titre;
    }

    public String getConditionObtention() {
        return conditionObtention;
    }

    @Override
    public String toString() {
        return "Badge [" + titre + "] - " + conditionObtention;
    }
}