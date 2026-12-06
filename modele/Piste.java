package modele;

/**
 * Représente une piste de ski (arc descendant) du domaine skiable.
 */
public class Piste extends Troncon {
    private NiveauPiste difficulte;
    private CategoriePiste typePiste;

    public Piste(int id, String nom, Lieu depart, Lieu arrivee, boolean etatOuvert,
                 double longueurKm, double tempsBaseMin, IndiceAffluence affluence,
                 NiveauPiste difficulte, CategoriePiste typePiste) {
        super(id, nom, depart, arrivee, etatOuvert, longueurKm, tempsBaseMin, affluence);
        this.difficulte = difficulte;
        this.typePiste = typePiste;
    }

    /**
     * Vérifie que la piste est ouverte et que sa difficulté ne dépasse pas le niveau du skieur.
     */
    @Override
    public boolean estEmpruntable(NiveauPiste nivSkieur) {
        if (!etatOuvert) {
            return false;
        }
        if (nivSkieur == null) {
            return true;
        }
        return this.difficulte.ordinal() <= nivSkieur.ordinal();
    }

    /**
     * Calcule le dénivelé descendu (en mètres) entre le départ et l'arrivée de la piste.
     * @return dénivelé en mètres
     */
    public int getDenivele() {
        return Math.max(0, depart.getAltitude() - arrivee.getAltitude());
    }

    public NiveauPiste getDifficulte() {
        return difficulte;
    }

    public CategoriePiste getTypePiste() {
        return typePiste;
    }

    @Override
    public String toString() {
        return String.format("PISTE [%d] %s (%s/%s) : %s -> %s | %.1f km | %.1f min (réel: %.1f min) | %s | %s",
                id, nom, difficulte, typePiste, depart.getNom(), arrivee.getNom(),
                longueurKm, tempsBaseMin, calculerTempsReel(), affluence, etatOuvert ? "OUVERTE" : "FERMÉE");
    }
}