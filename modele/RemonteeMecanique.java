package modele;

/**
 * Représente une remontée mécanique (arc montant) intégrant temps d'attente,
 * capacité horaire et flux estimé pour l'analyse des goulots d'étranglement.
 */
public class RemonteeMecanique extends Troncon {
    private CategorieRemontee typeRemontee;
    private double tempsAttenteMin;
    private int capaciteHoraire;
    private int fluxEstime;

    public RemonteeMecanique(int id, String nom, Lieu depart, Lieu arrivee, boolean etatOuvert,
                             double longueurKm, double tempsBaseMin, IndiceAffluence affluence,
                             CategorieRemontee typeRemontee, double tempsAttenteMin,
                             int capaciteHoraire, int fluxEstime) {
        super(id, nom, depart, arrivee, etatOuvert, longueurKm, tempsBaseMin, affluence);
        if (tempsAttenteMin < 0) {
            throw new IllegalArgumentException("Le temps d'attente ne peut pas être négatif.");
        }
        if (capaciteHoraire <= 0) {
            throw new IllegalArgumentException("La capacité horaire doit être strictement positive.");
        }
        if (fluxEstime < 0) {
            throw new IllegalArgumentException("Le flux estimé ne peut pas être négatif.");
        }
        this.typeRemontee = typeRemontee;
        this.tempsAttenteMin = tempsAttenteMin;
        this.capaciteHoraire = capaciteHoraire;
        this.fluxEstime = fluxEstime;
    }

    /**
     * Calcule le temps réel : (tempsBaseMin + tempsAttenteMin) * coefficient d'affluence.
     */
    @Override
    public double calculerTempsReel() {
        return (tempsBaseMin + tempsAttenteMin) * affluence.getCoefficient();
    }

    /**
     * Une remontée mécanique est accessible quel que soit le niveau technique, tant qu'elle est ouverte.
     */
    @Override
    public boolean estEmpruntable(NiveauPiste nivSkieur) {
        return etatOuvert;
    }

    /**
     * Calcule le taux de saturation de la remontée (fluxEstime / capaciteHoraire).
     * @return ratio de saturation (ex. 1.5 pour 150 %)
     */
    public double calculerTauxSaturation() {
        return (double) fluxEstime / capaciteHoraire;
    }

    public CategorieRemontee getTypeRemontee() {
        return typeRemontee;
    }

    public void setTypeRemontee(CategorieRemontee typeRemontee) {
        this.typeRemontee = typeRemontee;
    }

    public double getTempsAttenteMin() {
        return tempsAttenteMin;
    }

    public void setTempsAttenteMin(double tempsAttenteMin) {
        if (tempsAttenteMin < 0) {
            throw new IllegalArgumentException("Le temps d'attente ne peut pas être négatif.");
        }
        this.tempsAttenteMin = tempsAttenteMin;
    }

    public int getCapaciteHoraire() {
        return capaciteHoraire;
    }

    /**
     * Met à jour la capacité horaire (utilisé pour simuler une augmentation ou un remplacement).
     * @param capacite nouvelle capacité en skieurs/heure (strictement positive)
     */
    public void setCapaciteHoraire(int capacite) {
        if (capacite <= 0) {
            throw new IllegalArgumentException("La capacité horaire doit être strictement positive.");
        }
        this.capaciteHoraire = capacite;
    }

    public int getFluxEstime() {
        return fluxEstime;
    }

    public void setFluxEstime(int fluxEstime) {
        if (fluxEstime < 0) {
            throw new IllegalArgumentException("Le flux estimé ne peut pas être négatif.");
        }
        this.fluxEstime = fluxEstime;
    }

    @Override
    public String toString() {
        return String.format("REMONTÉE [%d] %s (%s) : %s -> %s | %.1f km | réel: %.1f min | %d/%d sk/h (%.0f%%) | %s",
                id, nom, typeRemontee, depart.getNom(), arrivee.getNom(),
                longueurKm, calculerTempsReel(), fluxEstime, capaciteHoraire,
                calculerTauxSaturation() * 100.0, etatOuvert ? "OUVERTE" : "FERMÉE");
    }
}