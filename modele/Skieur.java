package modele;

import java.util.ArrayList;

/**
 * Représente un client (skieur) de la station, son forfait, son journal de sorties et ses badges.
 */
public class Skieur {
    private int id;
    private String nom;
    private NiveauPiste niveauTechnique;
    private boolean forfaitActif;
    private ArrayList<Sortie> journalSorties;
    private ArrayList<Badge> badges;

    public Skieur(int id, String nom, NiveauPiste niveauTechnique, boolean forfaitActif) {
        this.id = id;
        this.nom = nom;
        this.niveauTechnique = niveauTechnique;
        this.forfaitActif = forfaitActif;
        this.journalSorties = new ArrayList<>();
        this.badges = new ArrayList<>();
    }

    /**
     * Valide et enregistre une sortie dans le journal personnel, puis attribue les badges mérités.
     * @param s sortie à enregistrer
     * @throws IllegalArgumentException si la marche n'est pas contiguë
     */
    public void enregistrerSortie(Sortie s) {
        if (s == null || !s.verifierCheminContigu()) {
            throw new IllegalArgumentException("La sortie n'est pas un chemin contigu valide.");
        }
        s.calculerStatistiques();
        journalSorties.add(s);
        verifierAttributionBadges(s);
    }

    private void verifierAttributionBadges(Sortie s) {
        for (Troncon t : s.getCheminEmprunte()) {
            if (t instanceof Piste && ((Piste) t).getTypePiste() == CategoriePiste.SNOWPARK) {
                ajouterBadgeSiAbsent("Explorateur du Snowpark", "Emprunter au moins un snowpark");
            }
            if (t.getArrivee().getAltitude() >= 2300) {
                ajouterBadgeSiAbsent("Sommet atteint", "Atteindre un sommet à 2300 m ou plus");
            }
        }
        if (getDistanceCumuleeKm() >= 100.0) {
            ajouterBadgeSiAbsent("100 km parcourus", "Cumuler 100 km sur la saison");
        }
    }

    private void ajouterBadgeSiAbsent(String titre, String condition) {
        if (!possedeBadge(titre)) {
            badges.add(new Badge(titre, condition));
        }
    }

    public boolean possedeBadge(String titre) {
        for (Badge b : badges) {
            if (b.getTitre().equalsIgnoreCase(titre)) {
                return true;
            }
        }
        return false;
    }

    public double getDistanceCumuleeKm() {
        double total = 0.0;
        for (Sortie s : journalSorties) {
            total += s.getDistanceTotaleKm();
        }
        return total;
    }

    public int getDeniveleCumuleTotalM() {
        int total = 0;
        for (Sortie s : journalSorties) {
            total += s.getDeniveleCumuleM();
        }
        return total;
    }

    public int getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public NiveauPiste getNiveauTechnique() {
        return niveauTechnique;
    }

    public void setNiveauTechnique(NiveauPiste niveauTechnique) {
        this.niveauTechnique = niveauTechnique;
    }

    public boolean isForfaitActif() {
        return forfaitActif;
    }

    public void setForfaitActif(boolean forfaitActif) {
        this.forfaitActif = forfaitActif;
    }

    public ArrayList<Sortie> getJournalSorties() {
        return journalSorties;
    }

    public ArrayList<Badge> getBadges() {
        return badges;
    }
}