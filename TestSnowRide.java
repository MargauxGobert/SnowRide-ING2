import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import modele.*;

/**
 * Suite de tests automatisés exécutant l'ensemble des scénarios du Plan de tests (Livrable 4)
 * sur le domaine de référence Saint-Gervais / Megève et le domaine fictif.
 */

public class TestSnowRide {
    private static int reussis = 0;
    private static int total = 0;

    private static void verifier(String id, String desc, boolean condition, String detail) {
        total++;
        if (condition) {
            reussis++;
            System.out.printf("[OK]    %-6s | %-48s | %s%n", id, desc, detail);
        } else {
            System.out.printf("[ECHEC] %-6s | %-48s | %s%n", id, desc, detail);
        }
    }

    public static void main(String[] args) throws IOException {
        String ficSGM = "data/saint_gervais_megeve.txt";
        String ficFictif = "data/domaine_fictif.txt";

        System.out.println("==============================================================================================");
        System.out.println("  EXECUTION DU PLAN DE TESTS SNOWRIDE (LIVRABLE 4 - SAINT-GERVAIS / MEGEVE)");
        System.out.println("==============================================================================================");

        // --- 2.1 TESTS UNITAIRES ---
        Station st = new Station();
        st.chargerDepuisFichier(ficSGM);
        DomaineSkiable d = st.getDomaine();

        Piste vardasses = (Piste) d.getTroncon(6);
        boolean tu01 = !vardasses.estEmpruntable(NiveauPiste.BLEUE)
                && vardasses.estEmpruntable(NiveauPiste.ROUGE)
                && vardasses.estEmpruntable(NiveauPiste.NOIRE);
        vardasses.setEtatOuvert(false);
        tu01 = tu01 && !vardasses.estEmpruntable(NiveauPiste.NOIRE);
        vardasses.setEtatOuvert(true);
        verifier("TU-01", "Piste.estEmpruntable (état et niveau)", tu01, "BLEUE=false, ROUGE/NOIRE=true, fermée=false");

        Piste pisteSG = (Piste) d.getTroncon(1);
        verifier("TU-02", "Piste.getDenivele()", pisteSG.getDenivele() == 550, "Dénivelé=" + pisteSG.getDenivele() + " m");

        RemonteeMecanique tcBettex = (RemonteeMecanique) d.getTroncon(2);
        tcBettex.setAffluence(IndiceAffluence.FAIBLE);
        double tF = tcBettex.calculerTempsReel();
        tcBettex.setAffluence(IndiceAffluence.MOYEN);
        double tM = tcBettex.calculerTempsReel();
        tcBettex.setAffluence(IndiceAffluence.FORT);
        double tFo = tcBettex.calculerTempsReel();
        verifier("TU-03", "RemonteeMecanique.calculerTempsReel()",
                tF == 12.0 && tM == 15.0 && tFo == 24.0, tF + " / " + tM + " / " + tFo + " min");

        double sat1 = tcBettex.calculerTauxSaturation();
        tcBettex.setCapaciteHoraire(2400);
        double sat2 = tcBettex.calculerTauxSaturation();
        tcBettex.setCapaciteHoraire(1600);
        verifier("TU-04", "RemonteeMecanique.calculerTauxSaturation()",
                Math.abs(sat1 - 1.5) < 1e-6 && Math.abs(sat2 - 1.0) < 1e-6, "150% -> 100%");

        Lieu lTest = new Lieu(2, "Mont d'Arbois", 1840);
        lTest.ajouterArcSortant(d.getTroncon(5));
        lTest.ajouterArcEntrant(d.getTroncon(2));
        lTest.ajouterService(new Service("Webcam", CategorieService.WEBCAM, "Vue"));
        verifier("TU-05", "Lieu listes bidirectionnelles & services",
                lTest.getArcsSortants().size() == 1 && lTest.getArcsEntrants().size() == 1
                        && lTest.possedeService(CategorieService.WEBCAM)
                        && !lTest.possedeService(CategorieService.POSTE_SECOURS), "sort=1, entr=1, WEBCAM=true");

        Sortie sortieTest = new Sortie(new ArrayList<>(Arrays.asList(
                d.getTroncon(0), d.getTroncon(2), d.getTroncon(3), d.getTroncon(1))));
        boolean contigu = sortieTest.verifierCheminContigu();
        sortieTest.calculerStatistiques();
        verifier("TU-06", "Sortie.verifierCheminContigu & stats",
                contigu && Math.abs(sortieTest.getDistanceTotaleKm() - 10.5) < 1e-6
                        && sortieTest.getDeniveleCumuleM() == 990
                        && Math.abs(sortieTest.getDureeTotaleMin() - 54.0) < 1e-6,
                String.format("%.1f km, %d m, %.1f min, %.2f km/h",
                        sortieTest.getDistanceTotaleKm(), sortieTest.getDeniveleCumuleM(),
                        sortieTest.getDureeTotaleMin(), sortieTest.getVitesseMoyenneKmh()));

        st.appliquerAlerteMeteo(true);
        boolean toutesFermees = true;
        for (Troncon t : d.getTroncons()) {
            if (t instanceof RemonteeMecanique && t.isEtatOuvert()) toutesFermees = false;
        }
        verifier("TU-07", "Station.appliquerAlerteMeteo(true)",
                st.isAlerteMeteoCritique() && toutesFermees, "5 remontées fermées");

        // --- 2.2 TESTS CHARGEMENT & PERSISTANCE ---
        DomaineSkiable dSgm = new DomaineSkiable();
        dSgm.charger(ficSGM);
        verifier("TC-01", "Chargement complet saint_gervais_megeve.txt",
                dSgm.getOrdre() == 6 && dSgm.getTaille() == 12
                        && dSgm.getLieu(0).getNom().equals("Saint-Gervais Village")
                        && ((RemonteeMecanique) dSgm.getTroncon(0)).getCapaciteHoraire() == 2800,
                "n=6, m=12, L'Alpin=2800");

        DomaineSkiable dFictif = new DomaineSkiable();
        dFictif.charger(ficFictif);
        verifier("TC-02", "Support multi-domaines indépendants",
                dFictif.getOrdre() == 6 && dFictif.getTaille() == 11 && dSgm.getTaille() == 12,
                "fictif(m=11) & SGM(m=12)");

        RemonteeMecanique rSave = (RemonteeMecanique) dSgm.getTroncon(2);
        rSave.setEtatOuvert(false);
        rSave.setCapaciteHoraire(3200);
        dSgm.sauvegarder("data/sgm_save.txt");
        DomaineSkiable dReload = new DomaineSkiable();
        dReload.charger("data/sgm_save.txt");
        RemonteeMecanique rReload = (RemonteeMecanique) dReload.getTroncon(2);
        verifier("TC-03", "Cycle sauvegarde -> rechargement",
                !rReload.isEtatOuvert() && rReload.getCapaciteHoraire() == 3200,
                "etatOuvert=false, cap=3200");
        new File("data/sgm_save.txt").delete();

        dSgm.charger(ficSGM); // reset propre
        verifier("TC-04", "Parsing services multiples (id=0)",
                dSgm.getLieu(0).getServices().size() == 3
                        && dSgm.getLieu(0).possedeService(CategorieService.LOCATION_SKI)
                        && dSgm.getLieu(0).possedeService(CategorieService.ECOLE_ESF)
                        && dSgm.getLieu(0).possedeService(CategorieService.POSTE_SECOURS),
                "3 services chargés");

        // --- 2.3 TESTS ALGORITHMES ---
        ArrayList<Lieu> bfs = dSgm.explorerLargeur(dSgm.getLieu(0));
        ArrayList<Integer> idsBfs = new ArrayList<>();
        for (Lieu l : bfs) idsBfs.add(l.getId());
        verifier("TA-01", "BFS explorerLargeur depuis 0",
                idsBfs.equals(Arrays.asList(0, 1, 2, 3, 5, 4)), "Ordre=" + idsBfs);

        ArrayList<Lieu> dfs = dSgm.explorerProfondeur_rec(dSgm.getLieu(0));
        verifier("TA-02", "DFS récursif sans boucle infinie", dfs.size() == 6, "Découverts=" + dfs.size());

        ArrayList<Troncon> chTemps = dSgm.retrouverChemin(dSgm.getLieu(3), dSgm.getLieu(2),
                dSgm.dijkstra(dSgm.getLieu(3), NiveauPiste.ROUGE, true));
        ArrayList<Troncon> chDist = dSgm.retrouverChemin(dSgm.getLieu(3), dSgm.getLieu(2),
                dSgm.dijkstra(dSgm.getLieu(3), NiveauPiste.ROUGE, false));
        verifier("TA-03", "Dijkstra Temps vs Distance (arcs parallèles)",
                chTemps.get(0).getNom().equals("Les Vardasses") && chDist.get(0).getNom().equals("WOSP Snowpark"),
                "Temps=" + chTemps.get(0).getNom() + ", Dist=" + chDist.get(0).getNom());

        ArrayList<Troncon> chVerte = dSgm.retrouverChemin(dSgm.getLieu(2), dSgm.getLieu(1),
                dSgm.dijkstra(dSgm.getLieu(2), NiveauPiste.VERTE, true));
        verifier("TA-04", "Dijkstra filtrage par niveau (VERTE)",
                chVerte.size() == 1 && chVerte.get(0).getNom().equals("Chateluy"),
                "Choisi=" + chVerte.get(0).getNom());

        verifier("TA-05", "Connexité forte initiale (inaccessibles & pièges)",
                dSgm.chercherSommetsInaccessibles(dSgm.getLieu(0)).isEmpty()
                        && dSgm.chercherSommetsPieges(dSgm.getLieu(0)).isEmpty(),
                "inaccessibles=[], pieges=[]");

        ArrayList<Troncon> circuit = dSgm.rechercherParcoursGlisse(dSgm.getLieu(1), NiveauPiste.BLEUE, 40.0);
        double dureeCircuit = dSgm.calculerCoutChemin(circuit, true);
        verifier("TA-06", "Parcours de glisse avec retour (<= 40 min)",
                !circuit.isEmpty() && circuit.get(0).getDepart().getId() == 1
                        && circuit.get(circuit.size() - 1).getArrivee().getId() == 1 && dureeCircuit <= 40.0,
                String.format("Circuit 1->2->1 en %.1f min (%.1f km)", dureeCircuit, dSgm.calculerCoutChemin(circuit, false)));

        ArrayList<RemonteeMecanique> goulots = dSgm.identifierGoulotsEtranglement(dSgm.getLieu(0));
        int impact = dSgm.testerImpactFermeture(goulots.get(0), dSgm.getLieu(0));
        verifier("TA-07", "Détection goulots & impact BFS",
                !goulots.isEmpty() && goulots.get(0).getId() == 2 && impact == 4,
                goulots.get(0).getNom() + " (150%, isolés=" + impact + ")");

        // --- 2.4 & 2.5 INTEGRATION ET FONCTIONNEL ---
        ArrayList<Troncon> ti01 = dSgm.retrouverChemin(dSgm.getLieu(0), dSgm.getLieu(4),
                dSgm.dijkstra(dSgm.getLieu(0), NiveauPiste.NOIRE, true));
        verifier("TI-01", "Itinéraire complet 0 -> 4 (NOIRE, TEMPS)",
                ti01.size() == 4 && Math.abs(dSgm.calculerCoutChemin(ti01, true) - 52.0) < 1e-6,
                "4 tronçons, 52.0 min");

        dSgm.getTroncon(11).setEtatOuvert(false);
        ArrayList<Lieu> piegesTi02 = dSgm.chercherSommetsPieges(dSgm.getLieu(0));
        verifier("TI-02", "Fermeture TC Mont d'Arbois -> Piège Megeve Bas",
                piegesTi02.size() == 1 && piegesTi02.get(0).getId() == 5, "Piège=" + piegesTi02);
        dSgm.getTroncon(11).setEtatOuvert(true);

        Station stInt = new Station();
        stInt.chargerDepuisFichier(ficSGM);
        Competition comp = new Competition("Défi", "DISTANCE");
        stInt.ajouterCompetition(comp);
        Skieur sk = new Skieur(1, "Margaux", NiveauPiste.ROUGE, false);
        stInt.ajouterSkieur(sk);
        sk.enregistrerSortie(sortieTest);
        verifier("TI-03", "Tracker -> Skieur -> Classement Competition",
                sk.getJournalSorties().size() == 1 && comp.getClassement().get(0) == sk,
                "Leader=" + comp.getClassement().get(0).getNom());

        verifier("TI-04", "Intégration analyse saturation", !goulots.isEmpty() && impact == 4, "Goulot détecté");

        ArrayList<Troncon> tf01 = dSgm.trouverItineraireVersService(dSgm.getLieu(4),
                CategorieService.RESTAURANT, NiveauPiste.NOIRE, true);
        verifier("TF-01", "CU-01 Itinéraire vers RESTAURANT depuis Mont Joly",
                tf01.size() == 2 && tf01.get(1).getArrivee().getId() == 2
                        && Math.abs(dSgm.calculerCoutChemin(tf01, true) - 9.5) < 1e-6,
                "Mont d'Arbois en 9.5 min");

        dSgm.getTroncon(6).setAffluence(IndiceAffluence.FORT);
        ArrayList<Troncon> tf02 = dSgm.retrouverChemin(dSgm.getLieu(3), dSgm.getLieu(2),
                dSgm.dijkstra(dSgm.getLieu(3), NiveauPiste.ROUGE, true));
        verifier("TF-02", "CU-02 Changement affluence Les Vardasses -> FORT",
                tf02.get(0).getNom().equals("WOSP Snowpark"), "Bascule sur " + tf02.get(0).getNom());
        dSgm.getTroncon(6).setAffluence(IndiceAffluence.FAIBLE);

        Sortie sPark = new Sortie(new ArrayList<>(Arrays.asList(dSgm.getTroncon(5), dSgm.getTroncon(7))));
        sk.enregistrerSortie(sPark);
        verifier("TF-03", "CU-03 Sortie Snowpark & badge",
                Math.abs(sPark.getDistanceTotaleKm() - 3.0) < 1e-6 && sPark.getDeniveleCumuleM() == 118
                        && sk.possedeBadge("Explorateur du Snowpark"),
                "3.0 km, 118 m, badge débloqué");

        sk.setForfaitActif(true);
        verifier("TF-04", "CU-04 Tableau de bord & achat forfait",
                stInt.getTarifForfaitJournee() == 65.0 && sk.isForfaitActif(), "65.00 €, forfaitActif=true");

        verifier("TF-05", "Evolution Client : Diagnostic goulot critique",
                goulots.get(0).calculerTauxSaturation() >= 1.5 && impact == 4, "150%, 4 sommets isolés");

        // --- 2.6 MODIFICATIONS DYNAMIQUES & STRATEGIES ---
        dSgm.getTroncon(3).setEtatOuvert(false);
        ArrayList<Troncon> tm01 = dSgm.retrouverChemin(dSgm.getLieu(2), dSgm.getLieu(1),
                dSgm.dijkstra(dSgm.getLieu(2), NiveauPiste.BLEUE, true));
        verifier("TM-01", "Contournement piste Les Clairieres fermée",
                tm01.get(0).getNom().equals("Chateluy") && Math.abs(dSgm.calculerCoutChemin(tm01, true) - 11.0) < 1e-6,
                "Chateluy (11.0 min)");
        dSgm.getTroncon(3).setEtatOuvert(true);

        dSgm.getTroncon(2).setEtatOuvert(false);
        ArrayList<Lieu> tm02 = dSgm.chercherSommetsInaccessibles(dSgm.getLieu(0));
        verifier("TM-02", "Fermeture TC Bettex -> 4 sommets isolés", tm02.size() == 4, "Isolés=" + tm02.size());
        dSgm.getTroncon(2).setEtatOuvert(true);

        RemonteeMecanique rGoulot = (RemonteeMecanique) dSgm.getTroncon(2);
        rGoulot.setCapaciteHoraire(2400);
        verifier("TM-03", "Stratégie 1 : Augmentation capacité à 2400",
                Math.abs(rGoulot.calculerTauxSaturation() - 1.0) < 1e-6
                        && dSgm.testerImpactFermeture(rGoulot, dSgm.getLieu(0)) == 4,
                "100%, 4 isolés si panne");

        rGoulot.setTypeRemontee(CategorieRemontee.TELEPHERIQUE);
        rGoulot.setCapaciteHoraire(3200);
        rGoulot.setTempsBaseMin(5.0);
        double temps03Apres = dSgm.calculerCoutChemin(dSgm.retrouverChemin(dSgm.getLieu(0), dSgm.getLieu(3),
                dSgm.dijkstra(dSgm.getLieu(0), NiveauPiste.NOIRE, true)), true);
        verifier("TM-04", "Stratégie 2 : Remplacement par Téléphérique",
                Math.abs(rGoulot.calculerTauxSaturation() - 0.75) < 1e-6 && Math.abs(temps03Apres - 40.0) < 1e-6,
                "75%, 0->3 en " + temps03Apres + " min");

        dSgm.charger(ficSGM); // reset
        rGoulot = (RemonteeMecanique) dSgm.getTroncon(2);
        dSgm.ajouterTroncon(new RemonteeMecanique(12, "TSD Bettex Express", dSgm.getLieu(1), dSgm.getLieu(2),
                true, 2.0, 6.0, IndiceAffluence.FAIBLE, CategorieRemontee.TELESIEGE, 2.0, 2000, 0));
        int capCumulee = rGoulot.getCapaciteHoraire() + 2000;
        int isolesDoublement = dSgm.testerImpactFermeture(rGoulot, dSgm.getLieu(0));
        verifier("TM-05", "Stratégie 3 : Doublement de remontée",
                capCumulee == 3600 && isolesDoublement == 0,
                "Cap=3600 sk/h (66.7%), isolés si panne=" + isolesDoublement);

        // --- 2.7 CAS LIMITES & EXCEPTIONS ---
        dSgm.charger(ficSGM);
        dSgm.getTroncon(2).setEtatOuvert(false);
        ArrayList<Troncon> tl01 = dSgm.retrouverChemin(dSgm.getLieu(0), dSgm.getLieu(4),
                dSgm.dijkstra(dSgm.getLieu(0), NiveauPiste.NOIRE, true));
        verifier("TL-01", "Destination inaccessible -> liste vide", tl01.isEmpty(), "taille=" + tl01.size());
        dSgm.getTroncon(2).setEtatOuvert(true);

        ArrayList<Troncon> tl02 = dSgm.retrouverChemin(dSgm.getLieu(4), dSgm.getLieu(3),
                dSgm.dijkstra(dSgm.getLieu(4), NiveauPiste.BLEUE, true));
        verifier("TL-02", "Aucun chemin compatible niveau BLEUE", tl02.isEmpty(), "taille=" + tl02.size());

        ArrayList<Troncon> tl03 = dSgm.retrouverChemin(dSgm.getLieu(1), dSgm.getLieu(1),
                dSgm.dijkstra(dSgm.getLieu(1), NiveauPiste.BLEUE, true));
        verifier("TL-03", "Départ == Arrivée (Le Bettex -> Le Bettex)", tl03.isEmpty(), "coût=0.0");

        boolean tl04Ok = false;
        try {
            new DomaineSkiable().charger("data/inexistant.txt");
        } catch (IOException e) {
            tl04Ok = true;
        }
        File fCorrompu = new File("data/corrompu_test.txt");
        try (FileWriter fw = new FileWriter(fCorrompu)) {
            fw.write("Err;Err;08:00;17:00;OK;100;50.0\n1\n0;A;1000;WEBCAM\n1\nPISTE;0;0;99;Bad;true;-1.5;5.0;FAIBLE;BLEUE;CLASSIQUE\n");
        }
        boolean tl04Corrompu = false;
        try {
            new DomaineSkiable().charger(fCorrompu.getPath());
        } catch (IllegalArgumentException e) {
            tl04Corrompu = true;
        } finally {
            fCorrompu.delete();
        }
        verifier("TL-04", "Fichier inexistant & fichier corrompu", tl04Ok && tl04Corrompu, "IOException & IllegalArgumentException");

        boolean tl05Ok = false;
        RemonteeMecanique alpin = (RemonteeMecanique) dSgm.getTroncon(0);
        try {
            alpin.setCapaciteHoraire(0);
        } catch (IllegalArgumentException e) {
            tl05Ok = (alpin.getCapaciteHoraire() == 2800);
        }
        verifier("TL-05", "Capacité nulle/négative rejetée", tl05Ok, "Exception levée, cap=2800 conservée");

        Sortie nonContigue = new Sortie(new ArrayList<>(Arrays.asList(dSgm.getTroncon(0), dSgm.getTroncon(9))));
        verifier("TL-06", "Rejet sortie non contiguë (0->1 puis 4->3)",
                !nonContigue.verifierCheminContigu(), "verifierCheminContigu()=false");

        System.out.println("==============================================================================================");
        System.out.printf("  BILAN FINAL : %d / %d TESTS RÉUSSIS%n", reussis, total);
        System.out.println("==============================================================================================");
    }
}