package modele;

import java.util.ArrayList;
import java.util.Comparator;

/**
 * Gère un classement communautaire entre skieurs de la station.
 */
public class Competition {
    private String nom;
    private String critereClassement; // "DISTANCE" ou "DENIVELE"
    private ArrayList<Skieur> participants;

    public Competition(String nom, String critereClassement) {
        this.nom = nom;
        this.critereClassement = critereClassement;
        this.participants = new ArrayList<>();
    }

    public void inscrireSkieur(Skieur s) {
        if (s != null && !participants.contains(s)) {
            participants.add(s);
        }
    }

    /**
     * Retourne la liste triée des skieurs selon le critère retenu. Complexité : O(s log s).
     * @return classement décroissant des participants
     */
    public ArrayList<Skieur> getClassement() {
        ArrayList<Skieur> copie = new ArrayList<>(participants);
        if ("DENIVELE".equalsIgnoreCase(critereClassement)) {
            copie.sort(Comparator.comparingInt(Skieur::getDeniveleCumuleTotalM).reversed());
        } else {
            copie.sort(Comparator.comparingDouble(Skieur::getDistanceCumuleeKm).reversed());
        }
        return copie;
    }

    public String getNom() {
        return nom;
    }

    public String getCritereClassement() {
        return critereClassement;
    }
}