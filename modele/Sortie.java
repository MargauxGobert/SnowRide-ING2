package modele;

import java.util.ArrayList;

/**
 * Représente une sortie de ski enregistrée dans le journal (marche dans le graphe).
 */
public class Sortie {
    private ArrayList<Troncon> cheminEmprunte;
    private double distanceTotaleKm;
    private double dureeTotaleMin;
    private int deniveleCumuleM;
    private double vitesseMoyenneKmh;

    public Sortie(ArrayList<Troncon> cheminEmprunte) {
        if (cheminEmprunte != null) {
            this.cheminEmprunte = new ArrayList<>(cheminEmprunte);
        } else {
            this.cheminEmprunte = new ArrayList<>();
        }
    }

    /**
     * Vérifie la continuité topologique de la marche : l'arrivée de chaque arc doit être
     * le point de départ du suivant. Complexité : O(k) pour k tronçons.
     */
    public boolean verifierCheminContigu() {
        if (cheminEmprunte.isEmpty()) {
            return false;
        }
        for (int i = 0; i < cheminEmprunte.size() - 1; i++) {
            Lieu arriveeCourante = cheminEmprunte.get(i).getArrivee();
            Lieu departSuivant = cheminEmprunte.get(i + 1).getDepart();
            if (arriveeCourante.getId() != departSuivant.getId()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Calcule la distance totale, la durée réelle cumulée, le dénivelé descendu
     * et la vitesse moyenne de la sortie. Complexité : O(k).
     */
    public void calculerStatistiques() {
        distanceTotaleKm = 0.0;
        dureeTotaleMin = 0.0;
        deniveleCumuleM = 0;

        for (Troncon t : cheminEmprunte) {
            distanceTotaleKm += t.getLongueurKm();
            dureeTotaleMin += t.calculerTempsReel();
            if (t instanceof Piste) {
                deniveleCumuleM += ((Piste) t).getDenivele();
            }
        }
        if (dureeTotaleMin > 0) {
            vitesseMoyenneKmh = distanceTotaleKm / (dureeTotaleMin / 60.0);
        } else {
            vitesseMoyenneKmh = 0.0;
        }
    }

    public ArrayList<Troncon> getCheminEmprunte() {
        return cheminEmprunte;
    }

    public double getDistanceTotaleKm() {
        return distanceTotaleKm;
    }

    public double getDureeTotaleMin() {
        return dureeTotaleMin;
    }

    public int getDeniveleCumuleM() {
        return deniveleCumuleM;
    }

    public double getVitesseMoyenneKmh() {
        return vitesseMoyenneKmh;
    }

    @Override
    public String toString() {
        return String.format("Sortie (%d tronçons) : %.2f km | %.1f min | D- %d m | %.2f km/h",
                cheminEmprunte.size(), distanceTotaleKm, dureeTotaleMin, deniveleCumuleM, vitesseMoyenneKmh);
    }
}