package vue;

import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import modele.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;


/**
 * Fenêtre principale graphique de SnowRide (Architecture MVC).
 * Combine la carte interactive du multigraphe et les outils Skieur ou Créateur.
 */
public class FenetrePrincipaleGUI extends JFrame {
    private final Station station;
    private final boolean modeCreateur;
    private final Skieur skieurActif;

    private PanneauCarteDomaine panneauCarte;
    private JLabel lblInfoHeader;
    private JLabel lblLieuSelectionne;

    // Composants Skieur
    private JComboBox<Lieu> cbDepart;
    private JComboBox<Lieu> cbArrivee;
    private JComboBox<NiveauPiste> cbNiveau;
    private JComboBox<String> cbCritere;
    private JComboBox<CategorieService> cbService;
    private JTextArea zoneResultatItineraire;
    private ArrayList<Troncon> dernierCheminCalcule = new ArrayList<>();

    private JComboBox<Lieu> cbDepartGlisse;
    private JSpinner spinnerBudget;
    private JTextArea zoneResultatGlisse;

    private JTextArea zoneTracker;
    private JLabel lblStatutForfait;
    private JButton btnAcheterForfait;

    // Composants Créateur
    private DefaultTableModel modeleTableTroncons;
    private JTable tableTroncons;
    private JTextArea zoneDiagnosticConnexite;
    private JTextArea zoneSaturation;
    private JComboBox<RemonteeMecanique> cbRemonteesGoulot;

    public FenetrePrincipaleGUI(Station station, boolean modeCreateur, Skieur skieurActif) {
        super("SnowRide — " + (modeCreateur ? "Mode Créateur / Gérant" : "Mode Skieur : " + skieurActif.getNom()));
        this.station = station;
        this.modeCreateur = modeCreateur;
        this.skieurActif = skieurActif;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 760);
        setMinimumSize(new Dimension(1080, 680));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(StyleUI.FOND_APP);

        root.add(creerHeader(), BorderLayout.NORTH);

        // --- Zone gauche : Carte interactive + barre d'info du sommet cliqué ---
        panneauCarte = new PanneauCarteDomaine(station.getDomaine());
        panneauCarte.actualiserDiagnosticConnexite();

        JPanel conteneurCarte = new JPanel(new BorderLayout(0, 6));
        conteneurCarte.setBackground(StyleUI.FOND_APP);
        conteneurCarte.setBorder(new EmptyBorder(10, 12, 10, 6));
        conteneurCarte.add(creerBarreNavigationCarte(), BorderLayout.NORTH);
        conteneurCarte.add(panneauCarte, BorderLayout.CENTER);
        conteneurCarte.add(creerBarreSousCarte(), BorderLayout.SOUTH);

        // --- Zone droite : Onglets adaptés au rôle ---
        JTabbedPane onglets = new JTabbedPane();
        onglets.setFont(StyleUI.FONT_SOUS_TITRE);
        onglets.setPreferredSize(new Dimension(450, 640));

        if (modeCreateur) {
            onglets.addTab("Administration", creerOngletAdministration());
            onglets.addTab("Saturation & Stratégies", creerOngletSaturation());
            onglets.addTab("Domaine & Fichiers", creerOngletFichiers());
        } else {
            onglets.addTab("Itinéraire", creerOngletItineraire());
            onglets.addTab("Parcours Glisse", creerOngletParcoursGlisse());
            onglets.addTab("Tracker", creerOngletTracker());
            onglets.addTab("Station & Forfait", creerOngletStation());
        }

        JPanel conteneurDroite = new JPanel(new BorderLayout());
        conteneurDroite.setBackground(StyleUI.FOND_APP);
        conteneurDroite.setBorder(new EmptyBorder(10, 6, 10, 12));
        conteneurDroite.add(onglets, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, conteneurCarte, conteneurDroite);
        split.setResizeWeight(0.64);
        split.setBorder(null);
        root.add(split, BorderLayout.CENTER);

        // Interaction clic sur un sommet de la carte
        panneauCarte.setOnLieuClique(lieu -> {
            StringBuilder srv = new StringBuilder();
            for (Service s : lieu.getServices()) {
                if (srv.length() > 0) srv.append(", ");
                srv.append(s.getTypeService());
            }
            lblLieuSelectionne.setText("Sélection : [" + lieu.getId() + "] " + lieu.getNom()
                    + " (" + lieu.getAltitude() + " m) | Services : "
                    + (srv.length() == 0 ? "Aucun" : srv));
            if (!modeCreateur && cbDepart != null) {
                cbDepart.setSelectedItem(lieu);
            }
        });

        setContentPane(root);
        rafraichirTout();
    }

    private JPanel creerHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(StyleUI.BLEU_NUIT);
        header.setBorder(new EmptyBorder(12, 18, 12, 18));

        JLabel logo = new JLabel("SNOWRIDE");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 22));
        logo.setForeground(Color.WHITE);

        lblInfoHeader = new JLabel();
        lblInfoHeader.setFont(StyleUI.FONT_TEXTE);
        lblInfoHeader.setForeground(new Color(210, 230, 250));

        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        gauche.setOpaque(false);
        gauche.add(logo);
        gauche.add(lblInfoHeader);

        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        droite.setOpaque(false);

        JButton btnSwitchDomaine = StyleUI.creerBouton("Changer de domaine", StyleUI.BLEU_ALPIN, Color.WHITE);
        btnSwitchDomaine.addActionListener(e -> basculerDomaineRapide());

        JButton btnDeconnexion = StyleUI.creerBouton("Changer de rôle", new Color(215, 75, 75), Color.WHITE);
        btnDeconnexion.addActionListener(e -> {
            new FenetreAccueilGUI(station).setVisible(true);
            dispose();
        });

        droite.add(btnSwitchDomaine);
        droite.add(btnDeconnexion);

        header.add(gauche, BorderLayout.WEST);
        header.add(droite, BorderLayout.EAST);
        return header;
    }

    private JPanel creerBarreSousCarte() {
        JPanel barre = StyleUI.creerCarte(new BorderLayout(10, 0));
        lblLieuSelectionne = new JLabel("Astuce : cliquez sur un sommet de la carte pour voir ses services ou définir votre départ.");
        lblLieuSelectionne.setFont(StyleUI.FONT_PETIT);
        lblLieuSelectionne.setForeground(StyleUI.TEXTE_SECONDAIRE);

        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        droite.setOpaque(false);

        // Lien cliquable vers le PDF du domaine skiable
        JLabel lienPdf = new JLabel("<html><u>Plan officiel du domaine (PDF)</u></html>");
        lienPdf.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lienPdf.setForeground(StyleUI.BLEU_ALPIN);
        lienPdf.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lienPdf.setToolTipText("Cliquer pour ouvrir ou télécharger le plan officiel en PDF");
        lienPdf.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                gererPlanPdfOfficiel();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                lienPdf.setForeground(StyleUI.BLEU_NUIT);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                lienPdf.setForeground(StyleUI.BLEU_ALPIN);
            }
        });

        JButton btnEffacer = StyleUI.creerBouton("Effacer tracé", StyleUI.BLEU_CLAIR, StyleUI.BLEU_NUIT);
        btnEffacer.addActionListener(e -> {
            dernierCheminCalcule.clear();
            panneauCarte.setCheminSurligne(null);
        });

        droite.add(lienPdf);
        droite.add(btnEffacer);

        barre.add(lblLieuSelectionne, BorderLayout.CENTER);
        barre.add(droite, BorderLayout.EAST);
        return barre;
    }

    private JPanel creerBarreNavigationCarte() {
        JPanel barre = StyleUI.creerCarte(new BorderLayout(10, 0));

        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        gauche.setOpaque(false);

        JButton btnZoomPlus = StyleUI.creerBouton(" + ", StyleUI.BLEU_ALPIN, Color.WHITE);
        btnZoomPlus.setToolTipText("Zoomer sur la carte");
        btnZoomPlus.addActionListener(e -> panneauCarte.zoomer());

        JButton btnZoomMoins = StyleUI.creerBouton(" − ", StyleUI.BLEU_ALPIN, Color.WHITE);
        btnZoomMoins.setToolTipText("Dézoomer");
        btnZoomMoins.addActionListener(e -> panneauCarte.dezoomer());

        JButton btnReset = StyleUI.creerBouton("Recentrer", StyleUI.BLEU_CLAIR, StyleUI.BLEU_NUIT);
        btnReset.addActionListener(e -> panneauCarte.reinitialiserVue());

        gauche.add(btnZoomPlus);
        gauche.add(btnZoomMoins);
        gauche.add(btnReset);

        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        droite.setOpaque(false);

        JCheckBox chkNoms = new JCheckBox("Tous les noms", false);
        chkNoms.setOpaque(false);
        chkNoms.setFont(StyleUI.FONT_PETIT);
        chkNoms.addActionListener(e -> panneauCarte.setAfficherToutesEtiquettes(chkNoms.isSelected()));

        JCheckBox chkPistes = new JCheckBox("Pistes", true);
        chkPistes.setOpaque(false);
        chkPistes.setFont(StyleUI.FONT_PETIT);
        chkPistes.addActionListener(e -> panneauCarte.setAfficherPistes(chkPistes.isSelected()));

        JCheckBox chkRemontees = new JCheckBox("Remontées", true);
        chkRemontees.setOpaque(false);
        chkRemontees.setFont(StyleUI.FONT_PETIT);
        chkRemontees.addActionListener(e -> panneauCarte.setAfficherRemontees(chkRemontees.isSelected()));

        droite.add(chkNoms);
        droite.add(chkPistes);
        droite.add(chkRemontees);

        barre.add(gauche, BorderLayout.WEST);
        barre.add(droite, BorderLayout.EAST);
        return barre;
    }

    // =========================================================================
    // ONGLETS MODE SKIEUR
    // =========================================================================

    private JPanel creerOngletItineraire() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(StyleUI.FOND_APP);
        p.setBorder(new EmptyBorder(10, 8, 8, 8));

        JPanel form = StyleUI.creerCarte(new GridLayout(0, 2, 8, 8));
        cbDepart = new JComboBox<>();
        cbArrivee = new JComboBox<>();
        cbNiveau = new JComboBox<>(NiveauPiste.values());
        cbNiveau.setSelectedItem(skieurActif.getNiveauTechnique());
        cbCritere = new JComboBox<>(new String[]{"Temps réel minimal (min)", "Distance minimale (km)"});
        cbService = new JComboBox<>(CategorieService.values());

        form.add(new JLabel("Départ :"));
        form.add(cbDepart);
        form.add(new JLabel("Arrivée (lieu) :"));
        form.add(cbArrivee);
        form.add(new JLabel("Niveau max :"));
        form.add(cbNiveau);
        form.add(new JLabel("Critère :"));
        form.add(cbCritere);
        form.add(new JLabel("Ou vers un service :"));
        form.add(cbService);

        JPanel actions = new JPanel(new GridLayout(2, 1, 0, 8));
        actions.setOpaque(false);
        JButton btnCalcLieu = StyleUI.creerBouton("Calculer vers ce lieu (Dijkstra)", StyleUI.BLEU_ALPIN, Color.WHITE);
        btnCalcLieu.addActionListener(e -> calculerItineraireLieu());
        JButton btnCalcService = StyleUI.creerBouton("Trouver le service le plus proche", StyleUI.SUCCES, Color.WHITE);
        btnCalcService.addActionListener(e -> calculerItineraireService());
        actions.add(btnCalcLieu);
        actions.add(btnCalcService);

        JPanel haut = new JPanel(new BorderLayout(0, 10));
        haut.setOpaque(false);
        haut.add(form, BorderLayout.CENTER);
        haut.add(actions, BorderLayout.SOUTH);

        zoneResultatItineraire = creerZoneTexte();
        JButton btnEnregistrerSortie = StyleUI.creerBouton("Enregistrer cet itinéraire dans mon Tracker", StyleUI.ACCENT_OR, StyleUI.BLEU_NUIT);
        btnEnregistrerSortie.addActionListener(e -> enregistrerDernierCheminDansTracker());

        JPanel bas = new JPanel(new BorderLayout(0, 8));
        bas.setOpaque(false);
        bas.add(new JScrollPane(zoneResultatItineraire), BorderLayout.CENTER);
        bas.add(btnEnregistrerSortie, BorderLayout.SOUTH);

        p.add(haut, BorderLayout.NORTH);
        p.add(bas, BorderLayout.CENTER);
        return p;
    }

    private JPanel creerOngletParcoursGlisse() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(StyleUI.FOND_APP);
        p.setBorder(new EmptyBorder(10, 8, 8, 8));

        JPanel form = StyleUI.creerCarte(new GridLayout(0, 2, 8, 8));
        cbDepartGlisse = new JComboBox<>();
        spinnerBudget = new JSpinner(new SpinnerNumberModel(40, 10, 240, 5));

        form.add(new JLabel("Point de départ & retour :"));
        form.add(cbDepartGlisse);
        form.add(new JLabel("Budget temps max (min) :"));
        form.add(spinnerBudget);

        JButton btnChercher = StyleUI.creerBouton("Générer un circuit de glisse (DFS borné)", StyleUI.BLEU_ALPIN, Color.WHITE);
        btnChercher.addActionListener(e -> {
            Lieu dep = (Lieu) cbDepartGlisse.getSelectedItem();
            if (dep == null) return;
            double budget = ((Number) spinnerBudget.getValue()).doubleValue();
            NiveauPiste niv = (NiveauPiste) cbNiveau.getSelectedItem();
            ArrayList<Troncon> circuit = station.getDomaine().rechercherParcoursGlisse(dep, niv, budget);
            dernierCheminCalcule = circuit;
            panneauCarte.setCheminSurligne(circuit);
            if (circuit.isEmpty()) {
                zoneResultatGlisse.setText("Aucun circuit avec retour possible en " + budget + " min pour le niveau " + niv + ".");
            } else {
                zoneResultatGlisse.setText(formaterChemin("Circuit de glisse (retour à " + dep.getNom() + ")", circuit));
            }
        });

        JPanel haut = new JPanel(new BorderLayout(0, 10));
        haut.setOpaque(false);
        haut.add(form, BorderLayout.CENTER);
        haut.add(btnChercher, BorderLayout.SOUTH);

        zoneResultatGlisse = creerZoneTexte();
        p.add(haut, BorderLayout.NORTH);
        p.add(new JScrollPane(zoneResultatGlisse), BorderLayout.CENTER);
        return p;
    }

    private JPanel creerOngletTracker() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(StyleUI.FOND_APP);
        p.setBorder(new EmptyBorder(10, 8, 8, 8));

        zoneTracker = creerZoneTexte();

        JButton btnAjoutManuel = StyleUI.creerBouton("Saisir une sortie manuelle (IDs tronçons)", StyleUI.BLEU_ALPIN, Color.WHITE);
        btnAjoutManuel.addActionListener(e -> {
            String saisie = JOptionPane.showInputDialog(this, "IDs des tronçons séparés par virgule (ex: 0,2,3,1) :");
            if (saisie == null || saisie.trim().isEmpty()) return;
            try {
                ArrayList<Troncon> marche = new ArrayList<>();
                for (String tok : saisie.split(",")) {
                    Troncon t = station.getDomaine().getTroncon(Integer.parseInt(tok.trim()));
                    if (t == null) throw new IllegalArgumentException("Tronçon inconnu : " + tok);
                    marche.add(t);
                }
                skieurActif.enregistrerSortie(new Sortie(marche));
                panneauCarte.setCheminSurligne(marche);
                rafraichirTracker();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Sortie invalide", JOptionPane.ERROR_MESSAGE);
            }
        });

        p.add(new JScrollPane(zoneTracker), BorderLayout.CENTER);
        p.add(btnAjoutManuel, BorderLayout.SOUTH);
        return p;
    }

    private JPanel creerOngletStation() {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(StyleUI.FOND_APP);
        p.setBorder(new EmptyBorder(10, 8, 8, 8));

        JPanel fiche = StyleUI.creerCarte(new GridLayout(0, 1, 0, 8));
        fiche.add(StyleUI.creerTitreSection("Informations en direct"));
        fiche.add(new JLabel("Station : " + station.getNom()));
        fiche.add(new JLabel("Description : " + station.getDescription()));
        fiche.add(new JLabel("Horaires : " + station.getHeureOuverture() + " - " + station.getHeureFermeture()));
        fiche.add(new JLabel("Météo : " + station.getBulletinMeteo() + "  |  Enneigement : " + station.getHauteurNeigeCm() + " cm"));
        fiche.add(new JLabel(String.format("Tarif forfait journée : %.2f €", station.getTarifForfaitJournee())));

        lblStatutForfait = new JLabel();
        lblStatutForfait.setFont(StyleUI.FONT_SOUS_TITRE);
        fiche.add(lblStatutForfait);

        btnAcheterForfait = StyleUI.creerBouton("Acheter mon forfait journée", StyleUI.SUCCES, Color.WHITE);
        btnAcheterForfait.addActionListener(e -> {
            skieurActif.setForfaitActif(true);
            GestionComptes.sauvegarderSkieurs(station.getSkieurs());
            rafraichirForfait();
            JOptionPane.showMessageDialog(this, "Forfait journée activé et sauvegardé sur votre compte !");
        });

        JComboBox<NiveauPiste> cbModifNiv = new JComboBox<>(NiveauPiste.values());
        cbModifNiv.setSelectedItem(skieurActif.getNiveauTechnique());
        JButton btnSauvNiv = StyleUI.creerBouton("Mettre à jour mon niveau", StyleUI.BLEU_ALPIN, Color.WHITE);
        btnSauvNiv.addActionListener(e -> {
            NiveauPiste nv = (NiveauPiste) cbModifNiv.getSelectedItem();
            skieurActif.setNiveauTechnique(nv);
            cbNiveau.setSelectedItem(nv);
            GestionComptes.sauvegarderSkieurs(station.getSkieurs());
            rafraichirHeader();
            JOptionPane.showMessageDialog(this, "Niveau sauvegardé : " + nv);
        });

        JPanel profilBox = StyleUI.creerCarte(new GridLayout(0, 1, 0, 8));
        profilBox.add(StyleUI.creerTitreSection("Mon Profil (" + skieurActif.getNom() + ")"));
        profilBox.add(btnAcheterForfait);
        profilBox.add(cbModifNiv);
        profilBox.add(btnSauvNiv);

        p.add(fiche, BorderLayout.NORTH);
        p.add(profilBox, BorderLayout.CENTER);
        return p;
    }

    // =========================================================================
    // ONGLETS MODE CRÉATEUR / GÉRANT
    // =========================================================================

    private JPanel creerOngletAdministration() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(StyleUI.FOND_APP);
        p.setBorder(new EmptyBorder(10, 8, 8, 8));

        modeleTableTroncons = new DefaultTableModel(new String[]{"ID", "Nom", "Type", "État", "Affluence"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        tableTroncons = new JTable(modeleTableTroncons);
        tableTroncons.setRowHeight(24);
        tableTroncons.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel boutons = new JPanel(new GridLayout(2, 2, 8, 8));
        boutons.setOpaque(false);

        JButton btnToggle = StyleUI.creerBouton("Ouvrir / Fermer", StyleUI.BLEU_ALPIN, Color.WHITE);
        btnToggle.addActionListener(e -> basculerEtatTronconSelectionne());

        JButton btnAffluence = StyleUI.creerBouton("Changer Affluence", StyleUI.ACCENT_OR, StyleUI.BLEU_NUIT);
        btnAffluence.addActionListener(e -> changerAffluenceSelectionnee());

        JButton btnMeteo = StyleUI.creerBouton("Alerte Météo Critique", StyleUI.PISTE_ROUGE, Color.WHITE);
        btnMeteo.addActionListener(e -> {
            station.appliquerAlerteMeteo(true);
            rafraichirTout();
        });

        JButton btnReouvrir = StyleUI.creerBouton("Tout rouvrir", StyleUI.SUCCES, Color.WHITE);
        btnReouvrir.addActionListener(e -> {
            station.appliquerAlerteMeteo(false);
            for (Troncon t : station.getDomaine().getTroncons()) t.setEtatOuvert(true);
            rafraichirTout();
        });

        boutons.add(btnToggle);
        boutons.add(btnAffluence);
        boutons.add(btnMeteo);
        boutons.add(btnReouvrir);

        zoneDiagnosticConnexite = creerZoneTexte();
        zoneDiagnosticConnexite.setRows(5);

        JPanel bas = new JPanel(new BorderLayout(0, 8));
        bas.setOpaque(false);
        bas.add(boutons, BorderLayout.NORTH);
        bas.add(new JScrollPane(zoneDiagnosticConnexite), BorderLayout.CENTER);

        p.add(new JScrollPane(tableTroncons), BorderLayout.CENTER);
        p.add(bas, BorderLayout.SOUTH);
        return p;
    }

    private JPanel creerOngletSaturation() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(StyleUI.FOND_APP);
        p.setBorder(new EmptyBorder(10, 8, 8, 8));

        zoneSaturation = creerZoneTexte();
        cbRemonteesGoulot = new JComboBox<>();

        JPanel simu = StyleUI.creerCarte(new GridLayout(0, 1, 0, 8));
        simu.add(StyleUI.creerTitreSection("Simuler une stratégie d'amélioration"));
        simu.add(cbRemonteesGoulot);

        JButton bStrat1 = StyleUI.creerBouton("Stratégie 1 : Augmenter capacité (+800 sk/h)", StyleUI.BLEU_ALPIN, Color.WHITE);
        bStrat1.addActionListener(e -> appliquerStrategie(1));

        JButton bStrat2 = StyleUI.creerBouton("Stratégie 2 : Remplacer par Téléphérique (3200 sk/h)", StyleUI.ACCENT_OR, StyleUI.BLEU_NUIT);
        bStrat2.addActionListener(e -> appliquerStrategie(2));

        JButton bStrat3 = StyleUI.creerBouton("Stratégie 3 : Doubler la remontée (+2000 sk/h)", StyleUI.SUCCES, Color.WHITE);
        bStrat3.addActionListener(e -> appliquerStrategie(3));

        simu.add(bStrat1);
        simu.add(bStrat2);
        simu.add(bStrat3);

        p.add(new JScrollPane(zoneSaturation), BorderLayout.CENTER);
        p.add(simu, BorderLayout.SOUTH);
        return p;
    }

    private JPanel creerOngletFichiers() {
        JPanel p = StyleUI.creerCarte(new GridLayout(0, 1, 0, 12));
        p.setBorder(new EmptyBorder(18, 16, 18, 16));
        p.add(StyleUI.creerTitreSection("Gestion multi-domaines & Persistance"));

        JButton btnSgm = StyleUI.creerBouton("Charger Saint-Gervais / Megève", StyleUI.BLEU_ALPIN, Color.WHITE);
        btnSgm.addActionListener(e -> chargerFichierDomaine("data/saint_gervais_megeve.txt"));

        JButton btnFictif = StyleUI.creerBouton("Charger Domaine Fictif de validation", StyleUI.BLEU_NUIT, Color.WHITE);
        btnFictif.addActionListener(e -> chargerFichierDomaine("data/domaine_fictif.txt"));

        JButton btnOuvrir = StyleUI.creerBouton("Ouvrir un autre fichier .txt...", StyleUI.BLEU_CLAIR, StyleUI.BLEU_NUIT);
        btnOuvrir.addActionListener(e -> {
            JFileChooser fc = new JFileChooser("data");
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                chargerFichierDomaine(fc.getSelectedFile().getPath());
            }
        });

        JButton btnSauver = StyleUI.creerBouton("Sauvegarder l'état actuel du domaine", StyleUI.SUCCES, Color.WHITE);
        btnSauver.addActionListener(e -> {
            JFileChooser fc = new JFileChooser("data");
            if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    station.getDomaine().sauvegarder(fc.getSelectedFile().getPath());
                    JOptionPane.showMessageDialog(this, "Domaine sauvegardé avec succès !");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        p.add(btnSgm);
        p.add(btnFictif);
        p.add(btnOuvrir);
        p.add(btnSauver);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(StyleUI.FOND_APP);
        wrapper.setBorder(new EmptyBorder(10, 8, 8, 8));
        wrapper.add(p, BorderLayout.NORTH);
        return wrapper;
    }

    // =========================================================================
    // LOGIQUE D'ACTIONS & RAFRAÎCHISSEMENT
    // =========================================================================

    private void calculerItineraireLieu() {
        Lieu dep = (Lieu) cbDepart.getSelectedItem();
        Lieu arr = (Lieu) cbArrivee.getSelectedItem();
        NiveauPiste niv = (NiveauPiste) cbNiveau.getSelectedItem();
        boolean critTemps = cbCritere.getSelectedIndex() == 0;
        if (dep == null || arr == null) return;

        if (dep.getId() == arr.getId()) {
            dernierCheminCalcule.clear();
            panneauCarte.setCheminSurligne(null);
            zoneResultatItineraire.setText("Vous êtes déjà à destination (" + dep.getNom() + ").");
            return;
        }
        DomaineSkiable d = station.getDomaine();
        ArrayList<Troncon> chemin = d.retrouverChemin(dep, arr, d.dijkstra(dep, niv, critTemps));
        dernierCheminCalcule = chemin;
        panneauCarte.setCheminSurligne(chemin);

        if (chemin.isEmpty()) {
            zoneResultatItineraire.setText("[ALERTE] Destination inaccessible pour le niveau " + niv + ".");
        } else {
            zoneResultatItineraire.setText(formaterChemin("Itinéraire optimal (" + (critTemps ? "Temps" : "Distance") + ")", chemin));
        }
    }

    private void calculerItineraireService() {
        Lieu dep = (Lieu) cbDepart.getSelectedItem();
        CategorieService srv = (CategorieService) cbService.getSelectedItem();
        NiveauPiste niv = (NiveauPiste) cbNiveau.getSelectedItem();
        boolean critTemps = cbCritere.getSelectedIndex() == 0;
        if (dep == null || srv == null) return;

        if (dep.possedeService(srv)) {
            panneauCarte.setCheminSurligne(null);
            zoneResultatItineraire.setText("Le service " + srv + " est déjà disponible sur " + dep.getNom() + " !");
            return;
        }
        ArrayList<Troncon> chemin = station.getDomaine().trouverItineraireVersService(dep, srv, niv, critTemps);
        dernierCheminCalcule = chemin;
        panneauCarte.setCheminSurligne(chemin);
        if (chemin.isEmpty()) {
            zoneResultatItineraire.setText("[ALERTE] Aucun service " + srv + " accessible.");
        } else {
            zoneResultatItineraire.setText(formaterChemin("Vers le service " + srv + " le plus proche", chemin));
        }
    }

    private void enregistrerDernierCheminDansTracker() {
        if (dernierCheminCalcule == null || dernierCheminCalcule.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Calculez d'abord un itinéraire valide.");
            return;
        }
        try {
            Sortie s = new Sortie(dernierCheminCalcule);
            skieurActif.enregistrerSortie(s);
            rafraichirTracker();
            JOptionPane.showMessageDialog(this, "Sortie enregistrée ! " + s);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void basculerEtatTronconSelectionne() {
        int row = tableTroncons.getSelectedRow();
        if (row < 0) return;
        int id = (int) modeleTableTroncons.getValueAt(row, 0);
        Troncon t = station.getDomaine().getTroncon(id);
        if (t != null) {
            t.setEtatOuvert(!t.isEtatOuvert());
            rafraichirTout();
        }
    }

    private void changerAffluenceSelectionnee() {
        int row = tableTroncons.getSelectedRow();
        if (row < 0) return;
        int id = (int) modeleTableTroncons.getValueAt(row, 0);
        Troncon t = station.getDomaine().getTroncon(id);
        if (t != null) {
            IndiceAffluence choix = (IndiceAffluence) JOptionPane.showInputDialog(this,
                    "Nouvelle affluence pour " + t.getNom() + " :", "Affluence",
                    JOptionPane.QUESTION_MESSAGE, null, IndiceAffluence.values(), t.getAffluence());
            if (choix != null) {
                t.setAffluence(choix);
                rafraichirTout();
            }
        }
    }

    private void appliquerStrategie(int num) {
        RemonteeMecanique r = (RemonteeMecanique) cbRemonteesGoulot.getSelectedItem();
        if (r == null) return;
        DomaineSkiable d = station.getDomaine();
        if (num == 1) {
            r.setCapaciteHoraire(r.getCapaciteHoraire() + 800);
        } else if (num == 2) {
            r.setTypeRemontee(CategorieRemontee.TELEPHERIQUE);
            r.setCapaciteHoraire(3200);
            r.setTempsBaseMin(Math.max(3.0, r.getTempsBaseMin() - 2.0));
        } else if (num == 3) {
            RemonteeMecanique doublon = new RemonteeMecanique(
                    d.getTaille(), r.getNom() + " Express", r.getDepart(), r.getArrivee(),
                    true, r.getLongueurKm(), Math.max(2.0, r.getTempsBaseMin() - 1.0),
                    IndiceAffluence.FAIBLE, CategorieRemontee.TELESIEGE, 2.0, 2000, 0);
            d.ajouterTroncon(doublon);
        }
        rafraichirTout();
    }

    private void basculerDomaineRapide() {
        String[] choix = {
                "Évasion Mont-Blanc Complet (16 lieux, 46 tronçons)",
                "Saint-Gervais / Megève - Référence Tests (6 lieux, 12 tronçons)",
                "Domaine Fictif de validation (6 lieux, 11 tronçons)"
        };
        String selection = (String) JOptionPane.showInputDialog(
                this, "Choisissez le domaine à charger :", "Multi-domaines SnowRide",
                JOptionPane.QUESTION_MESSAGE, null, choix, choix[0]);
        if (selection == null) return;

        if (selection.startsWith("Évasion")) {
            chargerFichierDomaine("data/evasion_mont_blanc_complet.txt");
        } else if (selection.startsWith("Saint-Gervais")) {
            chargerFichierDomaine("data/saint_gervais_megeve.txt");
        } else {
            chargerFichierDomaine("data/domaine_fictif.txt");
        }
    }

    private void chargerFichierDomaine(String chemin) {
        try {
            station.chargerDepuisFichier(chemin);
            panneauCarte.setDomaine(station.getDomaine());
            rafraichirTout();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur de chargement : " + ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private File trouverFichierPlanPdf() {
        String[] candidats = {
                "data/0321-CSaint+Gervais+Alpin+2024-2025-sansInfosBd.pdf",
                "data/images/0321-CSaint+Gervais+Alpin+2024-2025-sansInfosBd.pdf",
                "data/plan_saint_gervais.pdf",
                "data/images/plan_saint_gervais.pdf"
        };
        for (String chemin : candidats) {
            File f = new File(chemin);
            if (f.exists()) {
                return f;
            }
        }
        // Recherche automatique de n'importe quel fichier .pdf dans data/ ou data/images/
        for (String dossierNom : new String[]{"data", "data/images"}) {
            File dossier = new File(dossierNom);
            File[] fichiers = dossier.listFiles((dir, name) -> name.toLowerCase().endsWith(".pdf"));
            if (fichiers != null && fichiers.length > 0) {
                return fichiers[0];
            }
        }
        return null;
    }

    private void gererPlanPdfOfficiel() {
        File pdfSource = trouverFichierPlanPdf();
        if (pdfSource == null) {
            JOptionPane.showMessageDialog(this,
                    "Aucun fichier PDF trouvé.\nPlacez votre plan PDF dans le dossier 'data/' ou 'data/images/' du projet.",
                    "Plan PDF introuvable", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Object[] options = {"Télécharger le PDF", "Ouvrir directement", "Annuler"};
        int choix = JOptionPane.showOptionDialog(this,
                "Plan officiel : " + pdfSource.getName() + "\nQue souhaitez-vous faire ?",
                "Plan du domaine skiable (PDF)",
                JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null, options, options[0]);

        try {
            if (choix == 0) {
                // Téléchargement (copie vers le dossier choisi, par défaut Téléchargements)
                File dossierDefaut = new File(System.getProperty("user.home"), "Downloads");
                JFileChooser fc = new JFileChooser(dossierDefaut.exists() ? dossierDefaut : new File("."));
                fc.setDialogTitle("Enregistrer le plan du domaine skiable");
                fc.setSelectedFile(new File("Plan_Saint_Gervais_Megeve.pdf"));
                if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                    File destination = fc.getSelectedFile();
                    if (!destination.getName().toLowerCase().endsWith(".pdf")) {
                        destination = new File(destination.getParentFile(), destination.getName() + ".pdf");
                    }
                    Files.copy(pdfSource.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    int ouvrir = JOptionPane.showConfirmDialog(this,
                            "PDF téléchargé avec succès dans :\n" + destination.getAbsolutePath()
                                    + "\n\nVoulez-vous l'ouvrir maintenant ?",
                            "Téléchargement terminé", JOptionPane.YES_NO_OPTION);
                    if (ouvrir == JOptionPane.YES_OPTION && Desktop.isDesktopSupported()) {
                        Desktop.getDesktop().open(destination);
                    }
                }
            } else if (choix == 1) {
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(pdfSource);
                } else {
                    JOptionPane.showMessageDialog(this, "L'ouverture automatique n'est pas supportée sur ce système.");
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Erreur lors de l'accès au PDF : " + ex.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void rafraichirTout() {
        rafraichirHeader();
        panneauCarte.actualiserDiagnosticConnexite();

        DomaineSkiable d = station.getDomaine();
        if (!modeCreateur) {
            cbDepart.removeAllItems();
            cbArrivee.removeAllItems();
            cbDepartGlisse.removeAllItems();
            for (Lieu l : d.getSommets()) {
                cbDepart.addItem(l);
                cbArrivee.addItem(l);
                cbDepartGlisse.addItem(l);
            }
            if (d.getOrdre() > 4) cbArrivee.setSelectedIndex(4);
            rafraichirTracker();
            rafraichirForfait();
        } else {
            modeleTableTroncons.setRowCount(0);
            cbRemonteesGoulot.removeAllItems();
            for (Troncon t : d.getTroncons()) {
                String type = (t instanceof Piste) ? ((Piste) t).getDifficulte().name() : ((RemonteeMecanique) t).getTypeRemontee().name();
                modeleTableTroncons.addRow(new Object[]{
                        t.getId(), t.getNom(), type,
                        t.isEtatOuvert() ? "OUVERT" : "FERMÉ", t.getAffluence()
                });
                if (t instanceof RemonteeMecanique) {
                    cbRemonteesGoulot.addItem((RemonteeMecanique) t);
                }
            }
            rafraichirDiagnosticEtSaturation();
        }
    }

    private void rafraichirHeader() {
        String role = modeCreateur
                ? "CRÉATEUR / GÉRANT"
                : "SKIEUR : " + skieurActif.getNom() + " (" + skieurActif.getNiveauTechnique() + ")";
        lblInfoHeader.setText(station.getNom() + "  •  " + station.getBulletinMeteo()
                + " (" + station.getHauteurNeigeCm() + " cm)  •  " + role);
    }

    private void rafraichirForfait() {
        boolean actif = skieurActif.isForfaitActif();
        lblStatutForfait.setText("Statut forfait : " + (actif ? "ACTIF" : "NON ACHETÉ"));
        lblStatutForfait.setForeground(actif ? StyleUI.SUCCES : StyleUI.PISTE_ROUGE);
        btnAcheterForfait.setEnabled(!actif);
    }

    private void rafraichirTracker() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== JOURNAL DE ").append(skieurActif.getNom().toUpperCase()).append(" ===\n");
        sb.append(String.format("Distance cumulée : %.2f km | Dénivelé : %d m\n\n",
                skieurActif.getDistanceCumuleeKm(), skieurActif.getDeniveleCumuleTotalM()));
        sb.append("Sorties :\n");
        if (skieurActif.getJournalSorties().isEmpty()) {
            sb.append("  (Aucune sortie enregistrée)\n");
        } else {
            for (Sortie s : skieurActif.getJournalSorties()) sb.append("  • ").append(s).append("\n");
        }
        sb.append("\nBadges débloqués :\n");
        if (skieurActif.getBadges().isEmpty()) {
            sb.append("  (Aucun badge pour le moment)\n");
        } else {
            for (Badge b : skieurActif.getBadges()) sb.append("  ★ ").append(b).append("\n");
        }
        if (!station.getCompetitions().isEmpty()) {
            Competition c = station.getCompetitions().get(0);
            sb.append("\n=== CLASSEMENT (").append(c.getNom()).append(") ===\n");
            int rang = 1;
            for (Skieur s : c.getClassement()) {
                sb.append(String.format("  #%d %s — %.2f km (D- %d m)\n",
                        rang++, s.getNom(), s.getDistanceCumuleeKm(), s.getDeniveleCumuleTotalM()));
            }
        }
        zoneTracker.setText(sb.toString());
    }

    private void rafraichirDiagnosticEtSaturation() {
        DomaineSkiable d = station.getDomaine();
        Lieu racine = d.getLieu(0);
        ArrayList<Lieu> inacc = d.chercherSommetsInaccessibles(racine);
        ArrayList<Lieu> pieges = d.chercherSommetsPieges(racine);

        StringBuilder diag = new StringBuilder("=== DIAGNOSTIC ACCESSIBILITÉ (BFS) ===\n");
        if (inacc.isEmpty() && pieges.isEmpty()) {
            diag.append("[OK] Tout le domaine est fortement connexe depuis ").append(racine.getNom()).append(".");
        } else {
            if (!inacc.isEmpty()) diag.append("[ALERTE] Sommets INACCESSIBLES : ").append(inacc).append("\n");
            if (!pieges.isEmpty()) diag.append("[ALERTE] Sommets PIÈGES (sans retour) : ").append(pieges).append("\n");
        }
        zoneDiagnosticConnexite.setText(diag.toString());

        ArrayList<RemonteeMecanique> goulots = d.identifierGoulotsEtranglement(racine);
        HashMap<RemonteeMecanique, Integer> sollic = d.calculerSollicitationRemontees();
        StringBuilder sat = new StringBuilder("=== ANALYSE DES GOULOTS (>= 85 %) ===\n");
        if (goulots.isEmpty()) {
            sat.append("[OK] Aucune remontée saturée.\n");
        } else {
            for (RemonteeMecanique r : goulots) {
                int isoles = d.testerImpactFermeture(r, racine);
                sat.append(String.format("• %s (%s -> %s)\n   Saturation : %.1f%% (%d/%d sk/h)\n   Sollicitation Dijkstra : %d | Isolés si panne : %d\n\n",
                        r.getNom(), r.getDepart().getNom(), r.getArrivee().getNom(),
                        r.calculerTauxSaturation() * 100.0, r.getFluxEstime(), r.getCapaciteHoraire(),
                        sollic.getOrDefault(r, 0), isoles));
            }
        }
        zoneSaturation.setText(sat.toString());
    }

    private String formaterChemin(String titre, ArrayList<Troncon> chemin) {
        StringBuilder sb = new StringBuilder("=== " + titre + " ===\n\n");
        double km = 0, min = 0;
        for (int i = 0; i < chemin.size(); i++) {
            Troncon t = chemin.get(i);
            km += t.getLongueurKm();
            min += t.calculerTempsReel();
            sb.append(String.format("%d. %s (%s -> %s)\n   %.1f km | %.1f min\n",
                    i + 1, t.getNom(), t.getDepart().getNom(), t.getArrivee().getNom(),
                    t.getLongueurKm(), t.calculerTempsReel()));
        }
        Lieu arr = chemin.get(chemin.size() - 1).getArrivee();
        sb.append(String.format("\nTOTAL : %.2f km | %.1f min\nArrivée : %s (%d m)", km, min, arr.getNom(), arr.getAltitude()));
        return sb.toString();
    }

    private JTextArea creerZoneTexte() {
        JTextArea ta = new JTextArea();
        ta.setEditable(false);
        ta.setFont(new Font("Consolas", Font.PLAIN, 12));
        ta.setBackground(StyleUI.BLANC);
        ta.setForeground(StyleUI.TEXTE_PRINCIPAL);
        ta.setMargin(new Insets(8, 10, 8, 10));
        return ta;
    }
}