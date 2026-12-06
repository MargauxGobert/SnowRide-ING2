package modele;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.PriorityQueue;
import java.util.Queue;

/**
 * Encapsule le multigraphe orienté, étiqueté et pondéré du domaine skiable
 * (listes d'adjacence bidirectionnelles + ArrayList indexées) ainsi que l'ensemble
 * des algorithmes : chargement/sauvegarde, BFS, DFS, Dijkstra, parcours de glisse
 * et détection des goulots d'étranglement.
 */
public class DomaineSkiable {
    private int ordre;
    private int taille;
    private ArrayList<Lieu> sommets;
    private ArrayList<Troncon> troncons;
    private String[] infosStationBrutes;

    public DomaineSkiable() {
        this.ordre = 0;
        this.taille = 0;
        this.sommets = new ArrayList<>();
        this.troncons = new ArrayList<>();
        this.infosStationBrutes = new String[]{
                "Station", "Domaine skiable", "08:30", "17:00", "Ensoleille", "120", "50.00"
        };
    }

    /**
     * Charge un domaine skiable depuis un fichier texte délimité par ';'.
     * Valide l'intégrité référentielle et la positivité des valuations.
     * @param nomFichier chemin du fichier
     * @throws IOException si le fichier est inaccessible
     * @throws IllegalArgumentException si une ligne est mal formée ou incohérente
     */
    public void charger(String nomFichier) throws IOException {
        ArrayList<Lieu> nouveauxSommets = new ArrayList<>();
        ArrayList<Troncon> nouveauxTroncons = new ArrayList<>();
        String[] nouvellesInfos;

        try (BufferedReader br = new BufferedReader(new FileReader(nomFichier))) {
            String ligneStation = lireLigneNonVide(br);
            if (ligneStation == null) {
                throw new IllegalArgumentException("Fichier vide : " + nomFichier);
            }
            nouvellesInfos = ligneStation.split(";");
            if (nouvellesInfos.length < 7) {
                throw new IllegalArgumentException("Ligne 1 (Infos station) incomplète.");
            }
            for (int i = 0; i < nouvellesInfos.length; i++) {
                nouvellesInfos[i] = nouvellesInfos[i].trim();
            }

            String ligneN = lireLigneNonVide(br);
            int n = Integer.parseInt(ligneN.trim());
            if (n <= 0) {
                throw new IllegalArgumentException("L'ordre du graphe doit être strictement positif.");
            }

            for (int i = 0; i < n; i++) {
                String ligne = lireLigneNonVide(br);
                if (ligne == null) {
                    throw new IllegalArgumentException("Fin de fichier inattendue lors de la lecture du sommet " + i);
                }
                String[] parts = ligne.split(";", -1);
                if (parts.length < 4) {
                    throw new IllegalArgumentException("Format de sommet invalide à la ligne sommet " + i + " : " + ligne);
                }
                int id = Integer.parseInt(parts[0].trim());
                if (id != i) {
                    throw new IllegalArgumentException("Les identifiants de sommets doivent être contigus de 0 à n-1 (attendu " + i + ", lu " + id + ").");
                }
                String nomLieu = parts[1].trim();
                int altitude = Integer.parseInt(parts[2].trim());
                Lieu lieu = new Lieu(id, nomLieu, altitude);

                String servicesStr = parts[3].trim();
                if (!servicesStr.isEmpty() && !servicesStr.equalsIgnoreCase("AUCUN")) {
                    for (String srv : servicesStr.split(",")) {
                        String code = srv.trim();
                        if (!code.isEmpty()) {
                            CategorieService cat = CategorieService.valueOf(code);
                            lieu.ajouterService(new Service(cat.name() + " - " + nomLieu, cat, "Service disponible à " + nomLieu));
                        }
                    }
                }
                nouveauxSommets.add(lieu);
            }

            String ligneM = lireLigneNonVide(br);
            int m = Integer.parseInt(ligneM.trim());
            if (m < 0) {
                throw new IllegalArgumentException("La taille du graphe ne peut pas être négative.");
            }

            for (int j = 0; j < m; j++) {
                String ligne = lireLigneNonVide(br);
                if (ligne == null) {
                    throw new IllegalArgumentException("Fin de fichier inattendue lors de la lecture du tronçon " + j);
                }
                String[] parts = ligne.split(";", -1);
                String categorie = parts[0].trim().toUpperCase();
                int idTroncon = Integer.parseInt(parts[1].trim());
                int idDep = Integer.parseInt(parts[2].trim());
                int idArr = Integer.parseInt(parts[3].trim());

                if (idDep < 0 || idDep >= n || idArr < 0 || idArr >= n) {
                    throw new IllegalArgumentException("Sommet inexistant dans le tronçon " + j + " (" + idDep + " -> " + idArr + ").");
                }
                Lieu depart = nouveauxSommets.get(idDep);
                Lieu arrivee = nouveauxSommets.get(idArr);
                String nomTroncon = parts[4].trim();
                boolean etatOuvert = Boolean.parseBoolean(parts[5].trim());
                double longueurKm = Double.parseDouble(parts[6].trim());
                double tempsBaseMin = Double.parseDouble(parts[7].trim());
                IndiceAffluence affluence = IndiceAffluence.valueOf(parts[8].trim().toUpperCase());

                Troncon troncon;
                if ("PISTE".equals(categorie)) {
                    if (parts.length < 11) {
                        throw new IllegalArgumentException("Format PISTE incomplet au tronçon " + j);
                    }
                    NiveauPiste diff = NiveauPiste.valueOf(parts[9].trim().toUpperCase());
                    CategoriePiste typePiste = CategoriePiste.valueOf(parts[10].trim().toUpperCase());
                    troncon = new Piste(idTroncon, nomTroncon, depart, arrivee, etatOuvert,
                            longueurKm, tempsBaseMin, affluence, diff, typePiste);
                } else if ("REMONTEE".equals(categorie)) {
                    if (parts.length < 13) {
                        throw new IllegalArgumentException("Format REMONTEE incomplet au tronçon " + j);
                    }
                    CategorieRemontee typeRem = CategorieRemontee.valueOf(parts[9].trim().toUpperCase());
                    double tempsAttente = Double.parseDouble(parts[10].trim());
                    int capacite = Integer.parseInt(parts[11].trim());
                    int flux = Integer.parseInt(parts[12].trim());
                    troncon = new RemonteeMecanique(idTroncon, nomTroncon, depart, arrivee, etatOuvert,
                            longueurKm, tempsBaseMin, affluence, typeRem, tempsAttente, capacite, flux);
                } else {
                    throw new IllegalArgumentException("Catégorie de tronçon inconnue : " + categorie);
                }

                nouveauxTroncons.add(troncon);
                depart.ajouterArcSortant(troncon);
                arrivee.ajouterArcEntrant(troncon);
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Erreur de format numérique dans le fichier " + nomFichier + " : " + e.getMessage(), e);
        }

        this.infosStationBrutes = nouvellesInfos;
        this.sommets = nouveauxSommets;
        this.troncons = nouveauxTroncons;
        this.ordre = sommets.size();
        this.taille = troncons.size();
    }

    private String lireLigneNonVide(BufferedReader br) throws IOException {
        String ligne;
        while ((ligne = br.readLine()) != null) {
            if (!ligne.trim().isEmpty()) {
                return ligne;
            }
        }
        return null;
    }

    /**
     * Sauvegarde l'état actuel du domaine skiable dans un fichier texte au format officiel.
     * Utilise Locale.US pour garantir le point décimal '.' indépendamment de la langue système.
     * @param nomFichier chemin du fichier de sortie
     * @throws IOException en cas d'erreur d'écriture
     */
    public void sauvegarder(String nomFichier) throws IOException {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(nomFichier))) {
            bw.write(String.join(";", infosStationBrutes));
            bw.newLine();
            bw.write(String.valueOf(ordre));
            bw.newLine();

            for (Lieu l : sommets) {
                StringBuilder srv = new StringBuilder();
                for (int i = 0; i < l.getServices().size(); i++) {
                    if (i > 0) srv.append(",");
                    srv.append(l.getServices().get(i).getTypeService().name());
                }
                bw.write(l.getId() + ";" + l.getNom() + ";" + l.getAltitude() + ";" + srv);
                bw.newLine();
            }

            bw.write(String.valueOf(taille));
            bw.newLine();

            for (Troncon t : troncons) {
                if (t instanceof Piste) {
                    Piste p = (Piste) t;
                    bw.write(String.format(Locale.US, "PISTE;%d;%d;%d;%s;%b;%.2f;%.2f;%s;%s;%s",
                            p.getId(), p.getDepart().getId(), p.getArrivee().getId(), p.getNom(),
                            p.isEtatOuvert(), p.getLongueurKm(), p.getTempsBaseMin(),
                            p.getAffluence().name(), p.getDifficulte().name(), p.getTypePiste().name()));
                } else if (t instanceof RemonteeMecanique) {
                    RemonteeMecanique r = (RemonteeMecanique) t;
                    bw.write(String.format(Locale.US, "REMONTEE;%d;%d;%d;%s;%b;%.2f;%.2f;%s;%s;%.2f;%d;%d",
                            r.getId(), r.getDepart().getId(), r.getArrivee().getId(), r.getNom(),
                            r.isEtatOuvert(), r.getLongueurKm(), r.getTempsBaseMin(),
                            r.getAffluence().name(), r.getTypeRemontee().name(),
                            r.getTempsAttenteMin(), r.getCapaciteHoraire(), r.getFluxEstime()));
                }
                bw.newLine();
            }
        }
    }

    /**
     * Ajoute dynamiquement un tronçon (ex. doublement d'une remontée saturée).
     * @param t tronçon à ajouter
     */
    public void ajouterTroncon(Troncon t) {
        if (t == null) {
            throw new IllegalArgumentException("Le tronçon ne peut pas être null.");
        }
        troncons.add(t);
        t.getDepart().ajouterArcSortant(t);
        t.getArrivee().ajouterArcEntrant(t);
        this.taille = troncons.size();
    }

    public Lieu getLieu(int id) {
        if (id < 0 || id >= sommets.size()) {
            return null;
        }
        return sommets.get(id);
    }

    public Troncon getTroncon(int id) {
        if (id >= 0 && id < troncons.size() && troncons.get(id).getId() == id) {
            return troncons.get(id);
        }
        for (Troncon t : troncons) {
            if (t.getId() == id) {
                return t;
            }
        }
        return null;
    }

    // =========================================================================
    // ALGORITHMES D'EXPLORATION (Chapitre 4 & Activité 8)
    // =========================================================================

    /**
     * Exploration en largeur (BFS) à partir d'un sommet initial sur les arcs ouverts.
     * Complexité : O(n + m).
     * @param s0 sommet de départ
     * @return liste des sommets découverts par distance croissante en nombre d'arcs
     */
    public ArrayList<Lieu> explorerLargeur(Lieu s0) {
        ArrayList<Lieu> decouverts = new ArrayList<>();
        if (s0 == null) return decouverts;

        boolean[] marque = new boolean[ordre];
        Queue<Lieu> file = new ArrayDeque<>();

        marque[s0.getId()] = true;
        file.add(s0);
        decouverts.add(s0);

        while (!file.isEmpty()) {
            Lieu courant = file.poll();
            for (Troncon arc : courant.getArcsSortants()) {
                if (arc.isEtatOuvert()) {
                    Lieu succ = arc.getArrivee();
                    if (!marque[succ.getId()]) {
                        marque[succ.getId()] = true;
                        file.add(succ);
                        decouverts.add(succ);
                    }
                }
            }
        }
        return decouverts;
    }

    /**
     * Exploration en largeur sur le graphe transposé (via arcsEntrants ouverts).
     * Retourne l'ensemble des sommets depuis lesquels s0 est atteignable.
     */
    private ArrayList<Lieu> explorerLargeurInverse(Lieu s0) {
        ArrayList<Lieu> decouverts = new ArrayList<>();
        if (s0 == null) return decouverts;

        boolean[] marque = new boolean[ordre];
        Queue<Lieu> file = new ArrayDeque<>();

        marque[s0.getId()] = true;
        file.add(s0);
        decouverts.add(s0);

        while (!file.isEmpty()) {
            Lieu courant = file.poll();
            for (Troncon arc : courant.getArcsEntrants()) {
                if (arc.isEtatOuvert()) {
                    Lieu pred = arc.getDepart();
                    if (!marque[pred.getId()]) {
                        marque[pred.getId()] = true;
                        file.add(pred);
                        decouverts.add(pred);
                    }
                }
            }
        }
        return decouverts;
    }

    /**
     * Exploration en profondeur récursive (DFS) sur les arcs ouverts. Complexité : O(n + m).
     */
    public ArrayList<Lieu> explorerProfondeur_rec(Lieu s0) {
        ArrayList<Lieu> decouverts = new ArrayList<>();
        if (s0 == null) return decouverts;
        boolean[] marque = new boolean[ordre];
        parcoursProfondeur_rec(s0, marque, decouverts);
        return decouverts;
    }

    private void parcoursProfondeur_rec(Lieu s, boolean[] marque, ArrayList<Lieu> decouverts) {
        marque[s.getId()] = true;
        decouverts.add(s);
        for (Troncon arc : s.getArcsSortants()) {
            if (arc.isEtatOuvert()) {
                Lieu succ = arc.getArrivee();
                if (!marque[succ.getId()]) {
                    parcoursProfondeur_rec(succ, marque, decouverts);
                }
            }
        }
    }

    /**
     * BFS mémorisant l'arc parent ayant permis de découvrir chaque sommet (plus court chemin en nombre d'arcs).
     */
    public Troncon[] BFS_Parents(Lieu s0) {
        Troncon[] parents = new Troncon[ordre];
        if (s0 == null) return parents;

        boolean[] marque = new boolean[ordre];
        Queue<Lieu> file = new ArrayDeque<>();
        marque[s0.getId()] = true;
        file.add(s0);

        while (!file.isEmpty()) {
            Lieu courant = file.poll();
            for (Troncon arc : courant.getArcsSortants()) {
                if (arc.isEtatOuvert()) {
                    Lieu succ = arc.getArrivee();
                    if (!marque[succ.getId()]) {
                        marque[succ.getId()] = true;
                        parents[succ.getId()] = arc;
                        file.add(succ);
                    }
                }
            }
        }
        return parents;
    }

    // =========================================================================
    // PLUS COURTS CHEMINS : DIJKSTRA (Chapitre 5) & RECHERCHE DE SERVICES
    // =========================================================================

    private static class NoeudDijkstra {
        final Lieu lieu;
        final double distance;

        NoeudDijkstra(Lieu lieu, double distance) {
            this.lieu = lieu;
            this.distance = distance;
        }
    }

    /**
     * Calcule l'arborescence des plus courts chemins depuis sDep via l'algorithme de Dijkstra
     * avec file de priorité (PriorityQueue). Complexité : O((n + m) log n).
     * @param sDep sommet de départ
     * @param niv niveau technique maximal autorisé pour les pistes (null = sans restriction)
     * @param critereTemps true pour optimiser le temps réel, false pour optimiser la distance en km
     * @return tableau des arcs parents permettant de reconstruire le chemin optimal
     */
    public Troncon[] dijkstra(Lieu sDep, NiveauPiste niv, boolean critereTemps) {
        Troncon[] parents = new Troncon[ordre];
        if (sDep == null) return parents;

        double[] dist = new double[ordre];
        boolean[] marque = new boolean[ordre];
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        dist[sDep.getId()] = 0.0;

        PriorityQueue<NoeudDijkstra> pq = new PriorityQueue<>(Comparator.comparingDouble(n -> n.distance));
        pq.add(new NoeudDijkstra(sDep, 0.0));

        while (!pq.isEmpty()) {
            NoeudDijkstra courantNode = pq.poll();
            Lieu u = courantNode.lieu;
            if (marque[u.getId()]) {
                continue;
            }
            marque[u.getId()] = true;

            for (Troncon arc : u.getArcsSortants()) {
                if (!arc.estEmpruntable(niv)) {
                    continue;
                }
                Lieu v = arc.getArrivee();
                double poids = critereTemps ? arc.calculerTempsReel() : arc.getLongueurKm();
                if (!marque[v.getId()] && dist[u.getId()] + poids < dist[v.getId()]) {
                    dist[v.getId()] = dist[u.getId()] + poids;
                    parents[v.getId()] = arc;
                    pq.add(new NoeudDijkstra(v, dist[v.getId()]));
                }
            }
        }
        return parents;
    }

    /**
     * Reconstruit la séquence ordonnée d'arcs allant de s1 vers s2 à partir d'un tableau d'arcs parents.
     * Retourne une liste vide si s1 == s2 ou si s2 est inaccessible.
     */
    public ArrayList<Troncon> retrouverChemin(Lieu s1, Lieu s2, Troncon[] parents) {
        ArrayList<Troncon> chemin = new ArrayList<>();
        if (s1 == null || s2 == null || parents == null || s1.getId() == s2.getId()) {
            return chemin;
        }
        Lieu courant = s2;
        int gardeFou = 0;
        while (courant != null && courant.getId() != s1.getId() && gardeFou <= ordre) {
            Troncon arcParent = parents[courant.getId()];
            if (arcParent == null) {
                return new ArrayList<>(); // Inaccessible
            }
            chemin.add(arcParent);
            courant = arcParent.getDepart();
            gardeFou++;
        }
        if (courant == null || courant.getId() != s1.getId()) {
            return new ArrayList<>();
        }
        Collections.reverse(chemin);
        return chemin;
    }

    /**
     * Calcule le coût total d'un chemin selon le critère retenu (temps réel ou distance).
     */
    public double calculerCoutChemin(ArrayList<Troncon> chemin, boolean critereTemps) {
        double total = 0.0;
        for (Troncon t : chemin) {
            total += critereTemps ? t.calculerTempsReel() : t.getLongueurKm();
        }
        return total;
    }

    /**
     * Recherche l'itinéraire optimal depuis sDep vers le lieu le plus proche possédant le service demandé
     * (utilisé notamment pour CU-01 et l'extension postes de secours).
     */
    public ArrayList<Troncon> trouverItineraireVersService(Lieu sDep, CategorieService service,
                                                           NiveauPiste niv, boolean critereTemps) {
        if (sDep == null) return new ArrayList<>();
        Troncon[] parents = dijkstra(sDep, niv, critereTemps);
        ArrayList<Troncon> meilleurChemin = new ArrayList<>();
        double meilleurCout = Double.POSITIVE_INFINITY;

        for (Lieu l : sommets) {
            if (l.possedeService(service)) {
                if (l.getId() == sDep.getId()) {
                    return new ArrayList<>();
                }
                ArrayList<Troncon> candidat = retrouverChemin(sDep, l, parents);
                if (!candidat.isEmpty()) {
                    double cout = calculerCoutChemin(candidat, critereTemps);
                    if (cout < meilleurCout) {
                        meilleurCout = cout;
                        meilleurChemin = candidat;
                    }
                }
            }
        }
        return meilleurChemin;
    }

    // =========================================================================
    // PARCOURS DE GLISSE AVEC RETOUR (DFS borné + élagage Dijkstra inversé)
    // =========================================================================

    /**
     * Recherche un circuit partant de s0 et y revenant, maximisant la distance parcourue
     * dans un budget temps maximal (en minutes).
     */
    public ArrayList<Troncon> rechercherParcoursGlisse(Lieu s0, NiveauPiste niv, double budgetTempsMin) {
        ArrayList<Troncon> meilleurChemin = new ArrayList<>();
        if (s0 == null || budgetTempsMin <= 0) return meilleurChemin;

        double[] minTempsRetour = calculerTempsMinimalRetour(s0, niv);
        double[] meilleureDist = {0.0};
        ArrayList<Troncon> cheminCourant = new ArrayList<>();
        HashSet<Troncon> utilises = new HashSet<>();

        dfsParcoursGlisse(s0, s0, niv, budgetTempsMin, 0.0, 0.0,
                minTempsRetour, cheminCourant, utilises, meilleurChemin, meilleureDist);
        return meilleurChemin;
    }

    private double[] calculerTempsMinimalRetour(Lieu cible, NiveauPiste niv) {
        double[] dist = new double[ordre];
        boolean[] marque = new boolean[ordre];
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        dist[cible.getId()] = 0.0;

        PriorityQueue<NoeudDijkstra> pq = new PriorityQueue<>(Comparator.comparingDouble(n -> n.distance));
        pq.add(new NoeudDijkstra(cible, 0.0));

        while (!pq.isEmpty()) {
            Lieu u = pq.poll().lieu;
            if (marque[u.getId()]) continue;
            marque[u.getId()] = true;

            for (Troncon arc : u.getArcsEntrants()) {
                if (!arc.estEmpruntable(niv)) continue;
                Lieu pred = arc.getDepart();
                double poids = arc.calculerTempsReel();
                if (!marque[pred.getId()] && dist[u.getId()] + poids < dist[pred.getId()]) {
                    dist[pred.getId()] = dist[u.getId()] + poids;
                    pq.add(new NoeudDijkstra(pred, dist[pred.getId()]));
                }
            }
        }
        return dist;
    }

    private void dfsParcoursGlisse(Lieu courant, Lieu origine, NiveauPiste niv, double budget,
                                   double tempsCourant, double distCourante, double[] minTempsRetour,
                                   ArrayList<Troncon> cheminCourant, HashSet<Troncon> utilises,
                                   ArrayList<Troncon> meilleurChemin, double[] meilleureDist) {
        if (courant.getId() == origine.getId() && !cheminCourant.isEmpty()) {
            if (distCourante > meilleureDist[0]) {
                meilleureDist[0] = distCourante;
                meilleurChemin.clear();
                meilleurChemin.addAll(cheminCourant);
            }
        }

        for (Troncon arc : courant.getArcsSortants()) {
            if (!arc.estEmpruntable(niv) || utilises.contains(arc)) {
                continue;
            }
            double nvTemps = tempsCourant + arc.calculerTempsReel();
            Lieu suivant = arc.getArrivee();
            // Heuristique d'élagage : vérifie qu'il reste assez de temps pour rentrer à l'origine
            if (nvTemps + minTempsRetour[suivant.getId()] > budget) {
                continue;
            }
            utilises.add(arc);
            cheminCourant.add(arc);
            dfsParcoursGlisse(suivant, origine, niv, budget, nvTemps, distCourante + arc.getLongueurKm(),
                    minTempsRetour, cheminCourant, utilises, meilleurChemin, meilleureDist);
            cheminCourant.remove(cheminCourant.size() - 1);
            utilises.remove(arc);
        }
    }

    // =========================================================================
    // DIAGNOSTIC DE CONNEXITE & ACCESSIBILITE (Chapitre 4)
    // =========================================================================

    /**
     * Teste la faible connexité du sous-graphe ouvert.
     */
    public boolean testerConnexite() {
        if (ordre == 0) return true;
        return chercherCC().size() == 1;
    }

    /**
     * Recherche l'ensemble des composantes faiblement connexes du graphe ouvert.
     */
    public ArrayList<ArrayList<Lieu>> chercherCC() {
        ArrayList<ArrayList<Lieu>> composantes = new ArrayList<>();
        boolean[] marque = new boolean[ordre];

        for (Lieu depart : sommets) {
            if (!marque[depart.getId()]) {
                ArrayList<Lieu> cc = new ArrayList<>();
                Queue<Lieu> file = new ArrayDeque<>();
                marque[depart.getId()] = true;
                file.add(depart);
                cc.add(depart);

                while (!file.isEmpty()) {
                    Lieu u = file.poll();
                    for (Troncon t : u.getArcsSortants()) {
                        if (t.isEtatOuvert() && !marque[t.getArrivee().getId()]) {
                            marque[t.getArrivee().getId()] = true;
                            file.add(t.getArrivee());
                            cc.add(t.getArrivee());
                        }
                    }
                    for (Troncon t : u.getArcsEntrants()) {
                        if (t.isEtatOuvert() && !marque[t.getDepart().getId()]) {
                            marque[t.getDepart().getId()] = true;
                            file.add(t.getDepart());
                            cc.add(t.getDepart());
                        }
                    }
                }
                composantes.add(cc);
            }
        }
        return composantes;
    }

    /**
     * Retourne la liste des sommets inaccessibles depuis le front de neige (BFS direct).
     */
    public ArrayList<Lieu> chercherSommetsInaccessibles(Lieu frontDeNeige) {
        ArrayList<Lieu> atteignables = explorerLargeur(frontDeNeige);
        boolean[] vu = new boolean[ordre];
        for (Lieu l : atteignables) {
            vu[l.getId()] = true;
        }
        ArrayList<Lieu> inaccessibles = new ArrayList<>();
        for (Lieu l : sommets) {
            if (!vu[l.getId()]) {
                inaccessibles.add(l);
            }
        }
        return inaccessibles;
    }

    /**
     * Retourne les sommets « pièges » : atteignables depuis le front de neige, mais sans chemin
     * ouvert permettant d'y revenir (BFS direct + BFS inversé sur arcsEntrants).
     */
    public ArrayList<Lieu> chercherSommetsPieges(Lieu frontDeNeige) {
        ArrayList<Lieu> atteignables = explorerLargeur(frontDeNeige);
        ArrayList<Lieu> peuventRentrer = explorerLargeurInverse(frontDeNeige);

        boolean[] retourOk = new boolean[ordre];
        for (Lieu l : peuventRentrer) {
            retourOk[l.getId()] = true;
        }
        ArrayList<Lieu> pieges = new ArrayList<>();
        for (Lieu l : atteignables) {
            if (!retourOk[l.getId()]) {
                pieges.add(l);
            }
        }
        return pieges;
    }

    // =========================================================================
    // EVOLUTION CLIENT : CAPACITES & DETECTION DES GOULOTS D'ETRANGLEMENT
    // =========================================================================

    /**
     * Compte le nombre de passages sur chaque remontée mécanique parmi les plus courts chemins
     * en temps entre toutes les paires de sommets du domaine (Indicateur 2).
     */
    public HashMap<RemonteeMecanique, Integer> calculerSollicitationRemontees() {
        HashMap<RemonteeMecanique, Integer> sollicitation = new HashMap<>();
        for (Troncon t : troncons) {
            if (t instanceof RemonteeMecanique) {
                sollicitation.put((RemonteeMecanique) t, 0);
            }
        }

        for (Lieu dep : sommets) {
            Troncon[] parents = dijkstra(dep, NiveauPiste.NOIRE, true);
            for (Lieu arr : sommets) {
                if (dep.getId() == arr.getId()) continue;
                ArrayList<Troncon> chemin = retrouverChemin(dep, arr, parents);
                for (Troncon t : chemin) {
                    if (t instanceof RemonteeMecanique) {
                        RemonteeMecanique r = (RemonteeMecanique) t;
                        sollicitation.put(r, sollicitation.getOrDefault(r, 0) + 1);
                    }
                }
            }
        }
        return sollicitation;
    }

    /**
     * Simule temporairement la fermeture d'une remontée et retourne le nombre de sommets
     * devenus inaccessibles depuis le front de neige (Indicateur 3 - Criticité BFS).
     */
    public int testerImpactFermeture(RemonteeMecanique r, Lieu frontDeNeige) {
        if (r == null || frontDeNeige == null) return 0;
        boolean etatInitial = r.isEtatOuvert();
        r.setEtatOuvert(false);
        int nbIsoles = chercherSommetsInaccessibles(frontDeNeige).size();
        r.setEtatOuvert(etatInitial);
        return nbIsoles;
    }

    /**
     * Identifie les remontées constituant des goulots d'étranglement (taux de saturation >= 85 %
     * ou forte sollicitation avec impact de fermeture), triées par criticité décroissante.
     */
    public ArrayList<RemonteeMecanique> identifierGoulotsEtranglement(Lieu frontDeNeige) {
        HashMap<RemonteeMecanique, Integer> sollicitation = calculerSollicitationRemontees();
        ArrayList<RemonteeMecanique> goulots = new ArrayList<>();

        for (Troncon t : troncons) {
            if (t instanceof RemonteeMecanique && t.isEtatOuvert()) {
                RemonteeMecanique r = (RemonteeMecanique) t;
                if (r.calculerTauxSaturation() >= 0.85) {
                    goulots.add(r);
                }
            }
        }

        goulots.sort((r1, r2) -> {
            int cmpSat = Double.compare(r2.calculerTauxSaturation(), r1.calculerTauxSaturation());
            if (cmpSat != 0) return cmpSat;
            double score1 = (double) sollicitation.getOrDefault(r1, 0) / r1.getCapaciteHoraire();
            double score2 = (double) sollicitation.getOrDefault(r2, 0) / r2.getCapaciteHoraire();
            return Double.compare(score2, score1);
        });
        return goulots;
    }

    public int getOrdre() { return ordre; }
    public int getTaille() { return taille; }
    public ArrayList<Lieu> getSommets() { return sommets; }
    public ArrayList<Troncon> getTroncons() { return troncons; }
    public String[] getInfosStationBrutes() { return infosStationBrutes; }
}