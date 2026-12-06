package vue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.InputMismatchException;
import java.util.Scanner;
import modele.*;

/**
 * Vue console de l'architecture MVC.
 * Gère exclusivement les affichages formatés et la saisie sécurisée de l'utilisateur.
 */
public class VueConsole {
    private Scanner scanner;

    public VueConsole() {
        this.scanner = new Scanner(System.in);
    }

    public int lireEntier(String invite) {
        while (true) {
            System.out.print(invite);
            try {
                int valeur = scanner.nextInt();
                scanner.nextLine();
                return valeur;
            } catch (InputMismatchException e) {
                System.out.println("[Erreur] Veuillez saisir un nombre entier valide.");
                scanner.nextLine();
            }
        }
    }

    public double lireDouble(String invite) {
        while (true) {
            System.out.print(invite);
            try {
                return Double.parseDouble(scanner.nextLine().trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                System.out.println("[Erreur] Veuillez saisir un nombre décimal valide.");
            }
        }
    }

    public String lireTexte(String invite) {
        System.out.print(invite);
        return scanner.nextLine().trim();
    }

    /**
     * Lit une réponse oui/non de manière sécurisée (accepte oui, o, non, n).
     */
    public boolean lireOuiNon(String invite) {
        while (true) {
            System.out.print(invite);
            String reponse = scanner.nextLine().trim().toLowerCase();
            if (reponse.equals("oui") || reponse.equals("o") || reponse.equals("1")) {
                return true;
            }
            if (reponse.equals("non") || reponse.equals("n") || reponse.equals("0")) {
                return false;
            }
            System.out.println("[Erreur] Veuillez répondre par 'oui' ou 'non'.");
        }
    }

    public void afficherMessage(String msg) {
        System.out.println(msg);
    }

    public void afficherChoixProfilInitial(String nomStation) {
        System.out.println("\n====================================================");
        System.out.println("  BIENVENUE SUR SNOWRIDE - " + nomStation);
        System.out.println("====================================================");
        System.out.println("  Qui êtes-vous ?");
        System.out.println("  1. Utilisateur / Client (infos station, itinéraires, forfait, tracker)");
        System.out.println("  2. Créateur / Gérant (gestion domaine, météo, saturation)");
        System.out.println("  0. Quitter l'application");
        System.out.println("====================================================");
    }

    public void afficherMenuSkieur(String nomStation, Skieur skieur) {
        System.out.println("\n====================================================");
        System.out.println("  SNOWRIDE [MODE UTILISATEUR] - Station : " + nomStation);
        if (skieur != null) {
            System.out.println("  Compte : " + skieur.getNom()
                    + " | Niveau : " + skieur.getNiveauTechnique()
                    + " | Forfait : " + (skieur.isForfaitActif() ? "ACTIF" : "NON ACHETÉ"));
        }
        System.out.println("====================================================");
        System.out.println("  1. Tableau de bord de la station & Billetterie (CU-04)");
        System.out.println("  2. Consulter l'état des pistes, remontées et lieux");
        System.out.println("  3. Calculer un itinéraire personnalisé / vers un service (CU-01)");
        System.out.println("  4. Rechercher un parcours de glisse avec retour (DFS borné)");
        System.out.println("  5. Enregistrer une sortie (Tracker), badges & classement (CU-03)");
        System.out.println("  6. Modifier mon niveau de ski");
        System.out.println("  7. Changer de rôle (Utilisateur / Créateur)");
        System.out.println("  0. Quitter");
        System.out.println("====================================================");
    }

    public void afficherMenuCreateur(String nomStation) {
        System.out.println("\n====================================================");
        System.out.println("  SNOWRIDE [MODE CRÉATEUR / GÉRANT] - Station : " + nomStation);
        System.out.println("====================================================");
        System.out.println("  1. Consulter l'état complet du domaine (lieux & tronçons)");
        System.out.println("  2. Gérer ouverture/fermeture, affluence & météo (CU-02)");
        System.out.println("  3. Analyse de saturation & simulation d'améliorations");
        System.out.println("  4. Charger un autre domaine / Sauvegarder le domaine actuel");
        System.out.println("  5. Changer de rôle (Utilisateur / Créateur)");
        System.out.println("  0. Quitter");
        System.out.println("====================================================");
    }

    public void afficherInfosStation(Station s, Skieur skieur) {
        System.out.println("\n--- TABLEAU DE BORD DE LA STATION ---");
        System.out.println("Station     : " + s.getNom() + " - " + s.getDescription());
        System.out.println("Horaires    : " + s.getHeureOuverture() + " - " + s.getHeureFermeture());
        System.out.println("Météo/Neige : " + s.getBulletinMeteo() + " | " + s.getHauteurNeigeCm() + " cm");
        System.out.println("Alerte météo: " + (s.isAlerteMeteoCritique() ? "CRITIQUE (Remontées fermées)" : "Aucune"));
        System.out.printf("Forfait jour: %.2f €%n", s.getTarifForfaitJournee());
        if (skieur != null) {
            System.out.println("Skieur actif: " + skieur.getNom() + " (Niveau " + skieur.getNiveauTechnique()
                    + " | Forfait : " + (skieur.isForfaitActif() ? "ACTIF" : "NON ACHETÉ") + ")");
        }
    }

    public void afficherEtatDomaine(DomaineSkiable d) {
        System.out.println("\n--- LIEUX DU DOMAINE (" + d.getOrdre() + " sommets) ---");
        for (Lieu l : d.getSommets()) {
            System.out.println("  " + l + " | Services : " + l.getServices());
        }
        System.out.println("\n--- TRONÇONS DU DOMAINE (" + d.getTaille() + " arcs) ---");
        for (Troncon t : d.getTroncons()) {
            System.out.println("  " + t);
        }
    }

    public void afficherChemin(ArrayList<Troncon> chemin) {
        if (chemin == null || chemin.isEmpty()) {
            System.out.println("[Info] Aucun itinéraire disponible ou vous êtes déjà à destination.");
            return;
        }
        double totalKm = 0.0;
        double totalMin = 0.0;
        System.out.println("\n--- ITINÉRAIRE CALCULÉ ---");
        for (int i = 0; i < chemin.size(); i++) {
            Troncon t = chemin.get(i);
            totalKm += t.getLongueurKm();
            totalMin += t.calculerTempsReel();
            System.out.printf("  %d. %s : %s -> %s (%.1f km | %.1f min)%n",
                    i + 1, t.getNom(), t.getDepart().getNom(), t.getArrivee().getNom(),
                    t.getLongueurKm(), t.calculerTempsReel());
        }
        Lieu arrivee = chemin.get(chemin.size() - 1).getArrivee();
        System.out.printf("TOTAL : %.2f km | %.2f min | Arrivée : %s (%d m)%n",
                totalKm, totalMin, arrivee.getNom(), arrivee.getAltitude());
    }

    public void afficherAlerteConnexite(ArrayList<Lieu> inaccessibles, ArrayList<Lieu> pieges) {
        System.out.println("\n--- DIAGNOSTIC D'ACCESSIBILITÉ (BFS) ---");
        if (inaccessibles.isEmpty() && pieges.isEmpty()) {
            System.out.println("[OK] Tout le domaine est accessible et permet un retour sécurisé à la station.");
            return;
        }
        if (!inaccessibles.isEmpty()) {
            System.out.println("[ALERTE] Sommets devenus INACCESSIBLES (" + inaccessibles.size() + ") : " + inaccessibles);
        }
        if (!pieges.isEmpty()) {
            System.out.println("[ALERTE] Sommets PIÈGES sans remontée de retour (" + pieges.size() + ") : " + pieges);
        }
    }

    public void afficherIndicateursSaturation(ArrayList<RemonteeMecanique> goulots,
                                              HashMap<RemonteeMecanique, Integer> sollicitations,
                                              DomaineSkiable d, Lieu frontDeNeige) {
        System.out.println("\n--- ANALYSE DES GOULOTS D'ÉTRANGLEMENT ---");
        if (goulots.isEmpty()) {
            System.out.println("[OK] Aucune remontée ne dépasse le seuil critique de saturation (85 %).");
            return;
        }
        for (RemonteeMecanique r : goulots) {
            int nbPassages = sollicitations.getOrDefault(r, 0);
            int isoles = d.testerImpactFermeture(r, frontDeNeige);
            System.out.printf("  [GOULOT] %s (%s -> %s) | Saturation : %.1f%% (%d/%d sk/h) | Passages Dijkstra : %d | Sommets isolés si panne : %d%n",
                    r.getNom(), r.getDepart().getNom(), r.getArrivee().getNom(),
                    r.calculerTauxSaturation() * 100.0, r.getFluxEstime(), r.getCapaciteHoraire(),
                    nbPassages, isoles);
            if (isoles > 0) {
                System.out.println("     -> Recommandation : Prioritaire pour un DOUBLEMENT (point de passage unique sans alternative).");
            } else {
                System.out.println("     -> Recommandation : Envisager une augmentation de capacité ou un remplacement.");
            }
        }
    }

    public void afficherJournalSkieur(Skieur skieur, Competition comp) {
        System.out.println("\n--- TRACKER PERSONNEL DE " + skieur.getNom().toUpperCase() + " ---");
        System.out.printf("Cumul saison : %.2f km | Dénivelé descendu : %d m%n",
                skieur.getDistanceCumuleeKm(), skieur.getDeniveleCumuleTotalM());
        System.out.println("Sorties enregistrées :");
        for (Sortie s : skieur.getJournalSorties()) {
            System.out.println("  - " + s);
        }
        System.out.println("Badges débloqués : " + (skieur.getBadges().isEmpty() ? "Aucun" : skieur.getBadges()));
        if (comp != null) {
            System.out.println("\nClassement (" + comp.getNom() + ") :");
            int rang = 1;
            for (Skieur s : comp.getClassement()) {
                System.out.printf("  #%d %s - %.2f km (D- %d m)%n",
                        rang++, s.getNom(), s.getDistanceCumuleeKm(), s.getDeniveleCumuleTotalM());
            }
        }
    }
}