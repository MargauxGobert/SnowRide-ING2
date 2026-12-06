package modele;

import java.io.IOException;
import java.util.ArrayList;

/**
 * Centralise les informations générales de la station, le domaine skiable associé,
 * les profils skieurs et les compétitions.
 */
public class Station {
    private String nom;
    private String description;
    private String heureOuverture;
    private String heureFermeture;
    private String bulletinMeteo;
    private int hauteurNeigeCm;
    private boolean alerteMeteoCritique;
    private double tarifForfaitJournee;
    private DomaineSkiable domaine;
    private ArrayList<Skieur> skieurs;
    private ArrayList<Competition> competitions;

    public Station() {
        this.domaine = new DomaineSkiable();
        this.skieurs = new ArrayList<>();
        this.competitions = new ArrayList<>();
        this.alerteMeteoCritique = false;
    }

    /**
     * Charge une station complète et son multigraphe à partir d'un fichier texte.
     * @param nomFichier chemin du fichier texte
     * @throws IOException si le fichier est introuvable ou illisible
     */
    public void chargerDepuisFichier(String nomFichier) throws IOException {
        domaine.charger(nomFichier);
        String[] infos = domaine.getInfosStationBrutes();
        if (infos != null && infos.length >= 7) {
            this.nom = infos[0];
            this.description = infos[1];
            this.heureOuverture = infos[2];
            this.heureFermeture = infos[3];
            this.bulletinMeteo = infos[4];
            this.hauteurNeigeCm = Integer.parseInt(infos[5].trim());
            this.tarifForfaitJournee = Double.parseDouble(infos[6].trim());
        }
    }

    /**
     * Active ou désactive une alerte météo critique.
     * En cas d'alerte critique, toutes les remontées mécaniques basculent automatiquement à l'état Fermé.
     * @param alerte true pour déclencher l'alerte
     */
    public void appliquerAlerteMeteo(boolean alerte) {
        this.alerteMeteoCritique = alerte;
        if (alerte) {
            for (Troncon t : domaine.getTroncons()) {
                if (t instanceof RemonteeMecanique) {
                    t.setEtatOuvert(false);
                }
            }
        }
    }

    public void ajouterSkieur(Skieur s) {
        if (s != null && !skieurs.contains(s)) {
            skieurs.add(s);
            for (Competition c : competitions) {
                c.inscrireSkieur(s);
            }
        }
    }

    public void ajouterCompetition(Competition c) {
        if (c != null) {
            competitions.add(c);
            for (Skieur s : skieurs) {
                c.inscrireSkieur(s);
            }
        }
    }

    public String getNom() { return nom; }
    public String getDescription() { return description; }
    public String getHeureOuverture() { return heureOuverture; }
    public String getHeureFermeture() { return heureFermeture; }
    public String getBulletinMeteo() { return bulletinMeteo; }
    public int getHauteurNeigeCm() { return hauteurNeigeCm; }
    public boolean isAlerteMeteoCritique() { return alerteMeteoCritique; }
    public double getTarifForfaitJournee() { return tarifForfaitJournee; }
    public DomaineSkiable getDomaine() { return domaine; }
    public ArrayList<Skieur> getSkieurs() { return skieurs; }
    public ArrayList<Competition> getCompetitions() { return competitions; }
}