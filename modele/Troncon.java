package modele;

/**
 * Classe abstraite factorisant les propriétés communes aux arcs orientés du domaine
 * (pistes de ski et remontées mécaniques).
 */
public abstract class Troncon {
    protected int id;
    protected String nom;
    protected Lieu depart;
    protected Lieu arrivee;
    protected boolean etatOuvert;
    protected double longueurKm;
    protected double tempsBaseMin;
    protected IndiceAffluence affluence;

    /**
     * Construit un tronçon orienté entre deux lieux.
     */
    public Troncon(int id, String nom, Lieu depart, Lieu arrivee, boolean etatOuvert,
                   double longueurKm, double tempsBaseMin, IndiceAffluence affluence) {
        if (depart == null || arrivee == null) {
            throw new IllegalArgumentException("Un tronçon doit relier deux lieux valides.");
        }
        if (longueurKm <= 0 || tempsBaseMin <= 0) {
            throw new IllegalArgumentException("La longueur et le temps de base doivent être strictement positifs.");
        }
        this.id = id;
        this.nom = nom;
        this.depart = depart;
        this.arrivee = arrivee;
        this.etatOuvert = etatOuvert;
        this.longueurKm = longueurKm;
        this.tempsBaseMin = tempsBaseMin;
        this.affluence = affluence;
    }

    /**
     * Calcule le temps de traversée réel en tenant compte du coefficient d'affluence.
     * Formule : tempsBaseMin * coefficient d'affluence.
     * @return temps réel en minutes
     */
    public double calculerTempsReel() {
        return tempsBaseMin * affluence.getCoefficient();
    }

    /**
     * Détermine si le tronçon peut être emprunté par un skieur d'un niveau donné.
     * @param nivSkieur niveau technique du skieur
     * @return true si le tronçon est ouvert et compatible
     */
    public abstract boolean estEmpruntable(NiveauPiste nivSkieur);

    public int getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public Lieu getDepart() {
        return depart;
    }

    public Lieu getArrivee() {
        return arrivee;
    }

    public boolean isEtatOuvert() {
        return etatOuvert;
    }

    public void setEtatOuvert(boolean etatOuvert) {
        this.etatOuvert = etatOuvert;
    }

    public double getLongueurKm() {
        return longueurKm;
    }

    public double getTempsBaseMin() {
        return tempsBaseMin;
    }

    public void setTempsBaseMin(double tempsBaseMin) {
        if (tempsBaseMin <= 0) {
            throw new IllegalArgumentException("Le temps de base doit être strictement positif.");
        }
        this.tempsBaseMin = tempsBaseMin;
    }

    public IndiceAffluence getAffluence() {
        return affluence;
    }

    public void setAffluence(IndiceAffluence affluence) {
        this.affluence = affluence;
    }
}