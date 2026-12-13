package controleur;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import modele.*;
import vue.VueConsole;

/**
 * Contrôleur principal (pattern MVC) faisant le lien entre le modèle métier et la vue console.
 */

public class SnowRideController {
    private static final int MAX_TENTATIVES_MDP = 3;

    private Station station;
    private VueConsole vue;
    private Skieur skieurActif;
    private int prochainIdSkieur;

    public SnowRideController(Station station, VueConsole vue) {
        this.station = station;
        this.vue = vue;
        this.prochainIdSkieur = 1;
        initialiserDonneesCommunaute();
    }

    /**
     * Charge les comptes skieurs sauvegardés dans data/skieurs.txt.
     * Si aucun fichier n'existe encore, crée un jeu initial(Margaux, Oscar, Laura) et le sauvegarde. Cependant pas de code pré initilaisé pour le créateur.
     */
    private void initialiserDonneesCommunaute() {
        Competition comp = new Competition("Défi Kilométrage Saison", "DISTANCE");
        station.ajouterCompetition(comp);

        ArrayList<Skieur> skieursCharges = GestionComptes.chargerSkieurs();
        if (skieursCharges.isEmpty()) {
            station.ajouterSkieur(new Skieur(1, "Margaux", NiveauPiste.ROUGE, false));
            station.ajouterSkieur(new Skieur(2, "Oscar", NiveauPiste.NOIRE, true));
            station.ajouterSkieur(new Skieur(3, "Laura", NiveauPiste.BLEUE, true));
            prochainIdSkieur = 4;
            GestionComptes.sauvegarderSkieurs(station.getSkieurs());
        } else {
            int maxId = 0;
            for (Skieur s : skieursCharges) {
                station.ajouterSkieur(s);
                if (s.getId() > maxId) {
                    maxId = s.getId();
                }
            }
            prochainIdSkieur = maxId + 1;
        }
    }

    /**
     * Boucle principale : demande d'abord le rôle (Utilisateur ou Créateur), puis gère la connexion/création (prénom ou mot de passe).
     */
    public void lancerMenuPrincipal() {
        boolean continuerProgramme = true;

        while (continuerProgramme) {
            String nomStation = station.getNom() != null ? station.getNom() : "Non chargée";
            vue.afficherChoixProfilInitial(nomStation);
            int profil = vue.lireEntier("Votre choix : ");

            switch (profil) {
                case 1 -> {
                    if (connecterOuCreerSkieur()) {
                        continuerProgramme = boucleMenuSkieur();
                    }
                }
                case 2 -> {
                    if (connecterOuCreerCreateur()) {
                        continuerProgramme = boucleMenuCreateur();
                    }
                }
                case 0 -> {
                    vue.afficherMessage("Merci d'avoir utilisé SnowRide !");
                    continuerProgramme = false;
                }
                default -> vue.afficherMessage("[Erreur] Choix inconnu.");
            }
        }
    }

    /**
     * Flux Utilisateur : compte existant (prénom) ou nouveau compte (prénom, niveau, forfait + sauvegarde).
     */
    private boolean connecterOuCreerSkieur() {
        vue.afficherMessage("\n--- ESPACE UTILISATEUR (SKIEUR) ---");
        boolean dejaUnCompte = vue.lireOuiNon("Avez-vous déjà un compte ? (oui/non) : ");

        if (dejaUnCompte) {
            String prenom = vue.lireTexte("Quel est votre prénom ? : ");
            Skieur trouve = GestionComptes.trouverSkieurParPrenom(station.getSkieurs(), prenom);
            if (trouve != null) {
                this.skieurActif = trouve;
                vue.afficherMessage("\n[OK] Bon retour " + trouve.getNom() + " !");
                vue.afficherMessage("     Niveau retenu : " + trouve.getNiveauTechnique()
                        + " | Forfait : " + (trouve.isForfaitActif() ? "ACTIF" : "NON ACHETÉ"));
                return true;
            }
            vue.afficherMessage("[Info] Aucun compte trouvé au prénom '" + prenom + "'.");
            if (vue.lireOuiNon("Souhaitez-vous créer un compte avec ce prénom maintenant ? (oui/non) : ")) {
                return creerNouveauSkieur(prenom);
            }
            return false;
        } else {
            String prenom = vue.lireTexte("Quel est votre prénom ? : ");
            while (prenom.isEmpty()) {
                vue.afficherMessage("[Erreur] Le prénom ne peut pas être vide.");
                prenom = vue.lireTexte("Quel est votre prénom ? : ");
            }
            Skieur existant = GestionComptes.trouverSkieurParPrenom(station.getSkieurs(), prenom);
            if (existant != null) {
                vue.afficherMessage("[Info] Un compte existe déjà pour '" + existant.getNom()
                        + "' (Niveau " + existant.getNiveauTechnique() + "). Connexion automatique !");
                this.skieurActif = existant;
                return true;
            }
            return creerNouveauSkieur(prenom);
        }
    }

    private boolean creerNouveauSkieur(String prenom) {
        NiveauPiste niveau = choisirNiveau();
        boolean forfait = vue.lireOuiNon("Avez-vous déjà un forfait actif ? (oui/non) : ");

        Skieur nouveau = new Skieur(prochainIdSkieur++, prenom, niveau, forfait);
        station.ajouterSkieur(nouveau);
        GestionComptes.sauvegarderSkieurs(station.getSkieurs());
        this.skieurActif = nouveau;

        vue.afficherMessage("\n[OK] Compte créé et sauvegardé pour " + nouveau.getNom()
                + " (Niveau : " + nouveau.getNiveauTechnique()
                + " | Forfait : " + (nouveau.isForfaitActif() ? "ACTIF" : "NON ACHETÉ") + ").");
        return true;
    }

    /**
     * Flux Créateur : nouveau créateur (création + sauvegarde du mot de passe définitif)
     * ou créateur existant (vérification du mot de passe sauvegardé).
     */
    private boolean connecterOuCreerCreateur() {
        vue.afficherMessage("\n--- ESPACE CRÉATEUR / GÉRANT ---");
        boolean nouveauCreateur = vue.lireOuiNon("Êtes-vous un nouveau créateur ? (oui/non) : ");

        if (nouveauCreateur) {
            return creerNouveauMotDePasseCreateur();
        } else {
            ArrayList<String> mdps = GestionComptes.chargerMotsDePasseCreateurs();
            if (mdps.isEmpty()) {
                vue.afficherMessage("[Info] Aucun mot de passe créateur n'est encore enregistré.");
                if (vue.lireOuiNon("Souhaitez-vous créer votre mot de passe créateur maintenant ? (oui/non) : ")) {
                    return creerNouveauMotDePasseCreateur();
                }
                return false;
            }

            for (int essai = 1; essai <= MAX_TENTATIVES_MDP; essai++) {
                String mdp = vue.lireTexte("Entrez votre mot de passe créateur (essai " + essai + "/" + MAX_TENTATIVES_MDP + ") : ");
                if (GestionComptes.verifierMotDePasseCreateur(mdp)) {
                    vue.afficherMessage("[OK] Connexion créateur réussie. Accès aux modifications autorisé.");
                    return true;
                }
                vue.afficherMessage("[Erreur] Mot de passe incorrect.");
            }
            vue.afficherMessage("[Accès refusé] Nombre maximal de tentatives atteint. Retour à l'accueil.");
            return false;
        }
    }

    private boolean creerNouveauMotDePasseCreateur() {
        while (true) {
            String mdp = vue.lireTexte("Choisissez votre mot de passe créateur définitif : ");
            if (mdp.isEmpty()) {
                vue.afficherMessage("[Erreur] Le mot de passe ne peut pas être vide.");
                continue;
            }
            String confirmation = vue.lireTexte("Confirmez votre mot de passe créateur : ");
            if (!mdp.equals(confirmation)) {
                vue.afficherMessage("[Erreur] Les deux mots de passe ne correspondent pas. Veuillez recommencer.");
                continue;
            }
            GestionComptes.ajouterMotDePasseCreateur(mdp);
            vue.afficherMessage("[OK] Mot de passe créateur enregistré définitivement ! Accès aux modifications ouvert.");
            return true;
        }
    }

    private boolean boucleMenuSkieur() {
        while (true) {
            String nomStation = station.getNom() != null ? station.getNom() : "Non chargée";
            vue.afficherMenuSkieur(nomStation, skieurActif);
            int choix = vue.lireEntier("Votre choix : ");
            switch (choix) {
                case 1 -> gererBilletterieEtInfos();
                case 2 -> vue.afficherEtatDomaine(station.getDomaine());
                case 3 -> gererCalculItineraire();
                case 4 -> gererParcoursGlisse();
                case 5 -> gererTrackerSkieur();
                case 6 -> modifierNiveauSkieur();
                case 7 -> {
                    return true; // retour au choix Utilisateur / Créateur
                }
                case 0 -> {
                    vue.afficherMessage("Merci d'avoir utilisé SnowRide !");
                    return false;
                }
                default -> vue.afficherMessage("[Erreur] Choix inconnu.");
            }
        }
    }

    private boolean boucleMenuCreateur() {
        while (true) {
            String nomStation = station.getNom() != null ? station.getNom() : "Non chargée";
            vue.afficherMenuCreateur(nomStation);
            int choix = vue.lireEntier("Votre choix : ");
            switch (choix) {
                case 1 -> vue.afficherEtatDomaine(station.getDomaine());
                case 2 -> gererFermetureTroncon();
                case 3 -> gererAnalyseSaturation();
                case 4 -> gererFichiersDomaine();
                case 5 -> {
                    return true; // retour au choix Utilisateur / Créateur
                }
                case 0 -> {
                    vue.afficherMessage("Merci d'avoir utilisé SnowRide !");
                    return false;
                }
                default -> vue.afficherMessage("[Erreur] Choix inconnu.");
            }
        }
    }

    private void modifierNiveauSkieur() {
        NiveauPiste nouveauNiveau = choisirNiveau();
        skieurActif.setNiveauTechnique(nouveauNiveau);
        GestionComptes.sauvegarderSkieurs(station.getSkieurs());
        vue.afficherMessage("[OK] Nouveau niveau (" + nouveauNiveau + ") sauvegardé pour " + skieurActif.getNom() + ".");
    }

    private void gererBilletterieEtInfos() {
        vue.afficherInfosStation(station, skieurActif);
        if (!skieurActif.isForfaitActif()) {
            if (vue.lireOuiNon("Souhaitez-vous acheter un forfait journée ? (oui/non) : ")) {
                skieurActif.setForfaitActif(true);
                GestionComptes.sauvegarderSkieurs(station.getSkieurs());
                vue.afficherMessage("[OK] Forfait journée validé et sauvegardé sur le compte de " + skieurActif.getNom() + ".");
            }
        }
    }

    /**
     * Pilote le calcul d'itinéraire en proposant d'utiliser directement le niveau sauvegardé du skieur.
     */
    public void gererCalculItineraire() {
        DomaineSkiable d = station.getDomaine();
        vue.afficherEtatDomaine(d);
        int mode = vue.lireEntier("1 = Vers un lieu précis | 2 = Vers le service le plus proche (Restaurant, Secours...) : ");
        int idDep = vue.lireEntier("ID du lieu de départ : ");
        Lieu depart = d.getLieu(idDep);
        if (depart == null) {
            vue.afficherMessage("[Erreur] Lieu de départ inexistant.");
            return;
        }

        NiveauPiste niv = skieurActif.getNiveauTechnique();
        if (!vue.lireOuiNon("Utiliser votre niveau enregistré (" + niv + ") ? (oui/non) : ")) {
            niv = choisirNiveau();
        }
        boolean critereTemps = vue.lireEntier("Critère (1 = Temps minimal, 2 = Distance minimale) : ") == 1;

        if (mode == 1) {
            int idArr = vue.lireEntier("ID du lieu d'arrivée : ");
            Lieu arrivee = d.getLieu(idArr);
            if (arrivee == null) {
                vue.afficherMessage("[Erreur] Lieu d'arrivée inexistant.");
                return;
            }
            if (depart.getId() == arrivee.getId()) {
                vue.afficherMessage("Vous êtes déjà à destination (coût 0,0).");
                return;
            }
            Troncon[] parents = d.dijkstra(depart, niv, critereTemps);
            ArrayList<Troncon> chemin = d.retrouverChemin(depart, arrivee, parents);
            if (chemin.isEmpty()) {
                vue.afficherMessage("[ALERTE] Destination inaccessible avec vos critères actuels.");
            } else {
                vue.afficherChemin(chemin);
            }
        } else {
            CategorieService service = choisirService();
            ArrayList<Troncon> chemin = d.trouverItineraireVersService(depart, service, niv, critereTemps);
            if (depart.possedeService(service)) {
                vue.afficherMessage("[Info] Le service " + service + " est déjà présent sur votre lieu de départ !");
            } else if (chemin.isEmpty()) {
                vue.afficherMessage("[ALERTE] Aucun service " + service + " accessible.");
            } else {
                vue.afficherChemin(chemin);
            }
        }
    }

    private void gererParcoursGlisse() {
        DomaineSkiable d = station.getDomaine();
        int idDep = vue.lireEntier("ID du lieu de départ/retour : ");
        Lieu dep = d.getLieu(idDep);
        if (dep == null) {
            vue.afficherMessage("[Erreur] Lieu inexistant.");
            return;
        }
        NiveauPiste niv = skieurActif.getNiveauTechnique();
        if (!vue.lireOuiNon("Utiliser votre niveau enregistré (" + niv + ") ? (oui/non) : ")) {
            niv = choisirNiveau();
        }
        double budget = vue.lireDouble("Budget temps maximal (en minutes) : ");
        ArrayList<Troncon> circuit = d.rechercherParcoursGlisse(dep, niv, budget);
        if (circuit.isEmpty()) {
            vue.afficherMessage("[Info] Aucun circuit de retour possible dans ce budget temps.");
        } else {
            vue.afficherChemin(circuit);
        }
    }

    /**
     * Permet au créateur de modifier l'état ou l'affluence d'un tronçon, ou de déclencher l'alerte météo,
     * puis lance automatiquement le diagnostic BFS de connexité.
     */
    public void gererFermetureTroncon() {
        DomaineSkiable d = station.getDomaine();
        vue.afficherEtatDomaine(d);
        int action = vue.lireEntier("1 = Ouvrir/Fermer un tronçon | 2 = Modifier affluence | 3 = Déclencher alerte météo : ");
        if (action == 3) {
            station.appliquerAlerteMeteo(true);
            vue.afficherMessage("[ALERTE MÉTÉO] Toutes les remontées mécaniques ont été fermées.");
        } else {
            int idT = vue.lireEntier("ID du tronçon à modifier : ");
            Troncon t = d.getTroncon(idT);
            if (t == null) {
                vue.afficherMessage("[Erreur] Tronçon inexistant.");
                return;
            }
            if (action == 1) {
                t.setEtatOuvert(!t.isEtatOuvert());
                vue.afficherMessage("[OK] " + t.getNom() + " est désormais " + (t.isEtatOuvert() ? "OUVERT" : "FERMÉ") + ".");
            } else if (action == 2) {
                int aff = vue.lireEntier("Affluence (1 = FAIBLE, 2 = MOYEN, 3 = FORT) : ");
                IndiceAffluence idx = (aff == 1) ? IndiceAffluence.FAIBLE : (aff == 2 ? IndiceAffluence.MOYEN : IndiceAffluence.FORT);
                t.setAffluence(idx);
                vue.afficherMessage("[OK] Affluence de " + t.getNom() + " mise à jour : " + idx);
            }
        }
        Lieu racine = d.getLieu(0);
        vue.afficherAlerteConnexite(d.chercherSommetsInaccessibles(racine), d.chercherSommetsPieges(racine));
    }

    /**
     * Pilote l'analyse des goulots d'étranglement et permet de simuler les 3 stratégies d'amélioration.
     */
    public void gererAnalyseSaturation() {
        DomaineSkiable d = station.getDomaine();
        Lieu racine = d.getLieu(0);
        ArrayList<RemonteeMecanique> goulots = d.identifierGoulotsEtranglement(racine);
        HashMap<RemonteeMecanique, Integer> sollicitations = d.calculerSollicitationRemontees();
        vue.afficherIndicateursSaturation(goulots, sollicitations, d, racine);

        int sim = vue.lireEntier("Simuler une amélioration ? (0=Non, 1=Augmenter capacité, 2=Remplacer, 3=Doubler) : ");
        if (sim == 0) return;

        int idRem = vue.lireEntier("ID de la remontée ciblée : ");
        Troncon t = d.getTroncon(idRem);
        if (!(t instanceof RemonteeMecanique)) {
            vue.afficherMessage("[Erreur] L'ID saisi ne correspond pas à une remontée mécanique.");
            return;
        }
        RemonteeMecanique r = (RemonteeMecanique) t;

        try {
            if (sim == 1) {
                int cap = vue.lireEntier("Nouvelle capacité horaire (sk/h) : ");
                r.setCapaciteHoraire(cap);
            } else if (sim == 2) {
                int cap = vue.lireEntier("Capacité du nouvel équipement (sk/h) : ");
                double temps = vue.lireDouble("Nouveau temps de trajet (min) : ");
                r.setTypeRemontee(CategorieRemontee.TELEPHERIQUE);
                r.setCapaciteHoraire(cap);
                r.setTempsBaseMin(temps);
            } else if (sim == 3) {
                int cap = vue.lireEntier("Capacité de la nouvelle remontée parallèle (sk/h) : ");
                RemonteeMecanique doublon = new RemonteeMecanique(
                        d.getTaille(), r.getNom() + " Express", r.getDepart(), r.getArrivee(),
                        true, r.getLongueurKm(), Math.max(2.0, r.getTempsBaseMin() - 1.0),
                        IndiceAffluence.FAIBLE, CategorieRemontee.TELESIEGE, 2.0, cap, 0);
                d.ajouterTroncon(doublon);
                vue.afficherMessage("[OK] Remontée parallèle ajoutée. Sommets isolés si panne de "
                        + r.getNom() + " : " + d.testerImpactFermeture(r, racine));
            }
            vue.afficherIndicateursSaturation(d.identifierGoulotsEtranglement(racine),
                    d.calculerSollicitationRemontees(), d, racine);
        } catch (IllegalArgumentException e) {
            vue.afficherMessage("[Erreur] " + e.getMessage());
        }
    }

    /**
     * Enregistre une sortie saisie par le skieur et affiche le journal, les badges et le classement.
     */
    public void gererTrackerSkieur() {
        DomaineSkiable d = station.getDomaine();
        vue.afficherEtatDomaine(d);
        String saisie = vue.lireTexte("Saisissez les IDs des tronçons parcourus séparés par des virgules (ex: 0,2,3,1) : ");
        ArrayList<Troncon> marche = new ArrayList<>();
        try {
            for (String token : saisie.split(",")) {
                int id = Integer.parseInt(token.trim());
                Troncon t = d.getTroncon(id);
                if (t == null) throw new IllegalArgumentException("Tronçon inconnu : " + id);
                marche.add(t);
            }
            Sortie sortie = new Sortie(marche);
            skieurActif.enregistrerSortie(sortie);
            vue.afficherMessage("[OK] Sortie enregistrée : " + sortie);
        } catch (Exception e) {
            vue.afficherMessage("[Erreur] Impossible d'enregistrer la sortie : " + e.getMessage());
        }
        Competition comp = station.getCompetitions().isEmpty() ? null : station.getCompetitions().get(0);
        vue.afficherJournalSkieur(skieurActif, comp);
    }

    private void gererFichiersDomaine() {
        int choix = vue.lireEntier("1 = Charger un fichier | 2 = Sauvegarder le domaine actuel : ");
        String chemin = vue.lireTexte("Chemin du fichier (ex: data/domaine_fictif.txt) : ");
        try {
            if (choix == 1) {
                station.chargerDepuisFichier(chemin);
                vue.afficherMessage("[OK] Domaine '" + station.getNom() + "' chargé ("
                        + station.getDomaine().getOrdre() + " lieux, " + station.getDomaine().getTaille() + " tronçons).");
            } else {
                station.getDomaine().sauvegarder(chemin);
                vue.afficherMessage("[OK] Domaine sauvegardé dans " + chemin);
            }
        } catch (IOException | IllegalArgumentException e) {
            vue.afficherMessage("[Erreur fichier] " + e.getMessage());
        }
    }

    private NiveauPiste choisirNiveau() {
        int n = vue.lireEntier("Niveau de ski (1=VERTE, 2=BLEUE, 3=ROUGE, 4=NOIRE) : ");
        return switch (n) {
            case 1 -> NiveauPiste.VERTE;
            case 2 -> NiveauPiste.BLEUE;
            case 3 -> NiveauPiste.ROUGE;
            default -> NiveauPiste.NOIRE;
        };
    }

    private CategorieService choisirService() {
        int s = vue.lireEntier("Service (1=RESTAURANT, 2=BAR_SNACK, 3=AIRE_REPOS, 4=LOCATION_SKI, 5=ECOLE_ESF, 6=POSTE_SECOURS, 7=WEBCAM) : ");
        CategorieService[] vals = CategorieService.values();
        return (s >= 1 && s <= vals.length) ? vals[s - 1] : CategorieService.RESTAURANT;
    }
}
