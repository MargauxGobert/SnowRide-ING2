package vue;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import modele.*;

/**
 * Fenêtre d'accueil graphique de SnowRide :
 * bannière photo, choix du rôle (Utilisateur / Créateur) et gestion persistante des comptes.
 */
public class FenetreAccueilGUI extends JFrame {
    private final Station station;
    private int prochainIdSkieur = 1;

    public FenetreAccueilGUI(Station station) {
        super("SnowRide - Bienvenue sur le domaine skiable");
        this.station = station;
        initialiserComptes();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(860, 560);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(StyleUI.FOND_APP);

        // --- 1. Bandeau Photo / Titre en haut ---
        root.add(creerBanniere(), BorderLayout.NORTH);

        // --- 2. Deux cartes de choix au centre ---
        JPanel centre = new JPanel(new GridLayout(1, 2, 22, 0));
        centre.setBackground(StyleUI.FOND_APP);
        centre.setBorder(new EmptyBorder(24, 34, 28, 34));

        centre.add(creerCarteRole(
                "Espace Utilisateur / Client",
                "Calculez vos itinéraires optimaux, trouvez un restaurant ou les secours, lancez un parcours de glisse et suivez vos sorties (Tracker & Badges).",
                StyleUI.BLEU_ALPIN,
                "J'ai déjà un compte", e -> connexionSkieurExistant(),
                "Créer un nouveau compte", e -> creationNouveauSkieur()
        ));

        centre.add(creerCarteRole(
                "Espace Créateur / Gérant",
                "Administrez les pistes et remontées en temps réel, gérez l'alerte météo, détectez les goulots d'étranglement et simulez des améliorations.",
                StyleUI.BLEU_NUIT,
                "Connexion Créateur", e -> connexionCreateur(),
                "Nouveau Créateur (Créer MDP)", e -> creationCreateur()
        ));

        root.add(centre, BorderLayout.CENTER);

        // --- 3. Pied de page ---
        JLabel footer = new JLabel("Station chargée : " + station.getNom()
                + "  •  " + station.getDomaine().getOrdre() + " lieux, "
                + station.getDomaine().getTaille() + " tronçons  •  Projet ECE ING2", SwingConstants.CENTER);
        footer.setFont(StyleUI.FONT_PETIT);
        footer.setForeground(StyleUI.TEXTE_SECONDAIRE);
        footer.setBorder(new EmptyBorder(0, 10, 14, 10));
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void initialiserComptes() {
        if (station.getCompetitions().isEmpty()) {
            station.ajouterCompetition(new Competition("Défi Kilométrage Saison", "DISTANCE"));
        }
        if (station.getSkieurs().isEmpty()) {
            ArrayList<Skieur> charges = GestionComptes.chargerSkieurs();
            if (charges.isEmpty()) {
                station.ajouterSkieur(new Skieur(1, "Margaux", NiveauPiste.ROUGE, false));
                station.ajouterSkieur(new Skieur(2, "Oscar", NiveauPiste.NOIRE, true));
                station.ajouterSkieur(new Skieur(3, "Laura", NiveauPiste.BLEUE, true));
                GestionComptes.sauvegarderSkieurs(station.getSkieurs());
                prochainIdSkieur = 4;
            } else {
                int max = 0;
                for (Skieur s : charges) {
                    station.ajouterSkieur(s);
                    if (s.getId() > max) max = s.getId();
                }
                prochainIdSkieur = max + 1;
            }
        } else {
            for (Skieur s : station.getSkieurs()) {
                if (s.getId() >= prochainIdSkieur) prochainIdSkieur = s.getId() + 1;
            }
        }
    }

    private JPanel creerBanniere() {
        BufferedImage imgBanniere = chargerBanniere();
        JPanel banniere = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                if (imgBanniere != null) {
                    g2.drawImage(imgBanniere, 0, 0, getWidth(), getHeight(), null);
                    GradientPaint overlay = new GradientPaint(0, 0, new Color(10, 24, 46, 155),
                            0, getHeight(), new Color(10, 24, 46, 200));
                    g2.setPaint(overlay);
                    g2.fillRect(0, 0, getWidth(), getHeight());
                } else {
                    GradientPaint gp = new GradientPaint(0, 0, StyleUI.BLEU_NUIT, getWidth(), getHeight(), StyleUI.BLEU_ALPIN);
                    g2.setPaint(gp);
                    g2.fillRect(0, 0, getWidth(), getHeight());
                }
                g2.dispose();
            }
        };
        banniere.setPreferredSize(new Dimension(860, 195));
        banniere.setBorder(new EmptyBorder(24, 34, 24, 34));

        JLabel titre = new JLabel("SNOWRIDE");
        titre.setFont(new Font("Segoe UI", Font.BOLD, 34));
        titre.setForeground(Color.WHITE);

        JLabel sousTitre = new JLabel(station.getNom() + " — " + station.getDescription());
        sousTitre.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        sousTitre.setForeground(new Color(220, 236, 255));

        JLabel meteo = new JLabel("Horaires : " + station.getHeureOuverture() + " - " + station.getHeureFermeture()
                + "   |   Météo : " + station.getBulletinMeteo()
                + "   |   Neige : " + station.getHauteurNeigeCm() + " cm");
        meteo.setFont(new Font("Segoe UI", Font.BOLD, 12));
        meteo.setForeground(StyleUI.ACCENT_OR);

        JPanel textes = new JPanel();
        textes.setOpaque(false);
        textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
        textes.add(titre);
        textes.add(Box.createVerticalStrut(4));
        textes.add(sousTitre);
        textes.add(Box.createVerticalStrut(12));
        textes.add(meteo);

        banniere.add(textes, BorderLayout.SOUTH);
        return banniere;
    }

    private BufferedImage chargerBanniere() {
        String[] fichiers = {
                "data/images/banniere_ski.jpg",
                "data/images/banniere_ski.png",
                "data/images/image_e8c42a.jpg"
        };
        for (String chemin : fichiers) {
            File f = new File(chemin);
            if (f.exists()) {
                try {
                    return ImageIO.read(f);
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    private JPanel creerCarteRole(String titre, String desc, Color couleurAccent,
                                  String txtBtn1, java.awt.event.ActionListener act1,
                                  String txtBtn2, java.awt.event.ActionListener act2) {
        JPanel carte = StyleUI.creerCarte(new BorderLayout(0, 14));

        JLabel lblTitre = new JLabel(titre);
        lblTitre.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTitre.setForeground(couleurAccent);

        JTextArea txtDesc = new JTextArea(desc);
        txtDesc.setFont(StyleUI.FONT_TEXTE);
        txtDesc.setForeground(StyleUI.TEXTE_SECONDAIRE);
        txtDesc.setLineWrap(true);
        txtDesc.setWrapStyleWord(true);
        txtDesc.setEditable(false);
        txtDesc.setOpaque(false);

        JPanel boutons = new JPanel(new GridLayout(2, 1, 0, 10));
        boutons.setOpaque(false);
        JButton b1 = StyleUI.creerBouton(txtBtn1, couleurAccent, Color.WHITE);
        b1.addActionListener(act1);
        JButton b2 = StyleUI.creerBouton(txtBtn2, StyleUI.BLEU_CLAIR, StyleUI.BLEU_NUIT);
        b2.addActionListener(act2);
        boutons.add(b1);
        boutons.add(b2);

        carte.add(lblTitre, BorderLayout.NORTH);
        carte.add(txtDesc, BorderLayout.CENTER);
        carte.add(boutons, BorderLayout.SOUTH);
        return carte;
    }

    private void connexionSkieurExistant() {
        String prenom = JOptionPane.showInputDialog(this, "Quel est votre prénom ?", "Connexion Skieur", JOptionPane.QUESTION_MESSAGE);
        if (prenom == null || prenom.trim().isEmpty()) return;

        Skieur trouve = GestionComptes.trouverSkieurParPrenom(station.getSkieurs(), prenom);
        if (trouve != null) {
            ouvrirInterfacePrincipale(false, trouve);
        } else {
            int rep = JOptionPane.showConfirmDialog(this,
                    "Aucun compte trouvé pour '" + prenom + "'. Voulez-vous créer votre compte maintenant ?",
                    "Compte introuvable", JOptionPane.YES_NO_OPTION);
            if (rep == JOptionPane.YES_OPTION) {
                creationNouveauSkieurAvecPrenom(prenom.trim());
            }
        }
    }

    private void creationNouveauSkieur() {
        creationNouveauSkieurAvecPrenom("");
    }

    private void creationNouveauSkieurAvecPrenom(String prenomInitial) {
        JTextField champPrenom = new JTextField(prenomInitial);
        JComboBox<NiveauPiste> comboNiv = new JComboBox<>(NiveauPiste.values());
        JCheckBox checkForfait = new JCheckBox("J'ai déjà un forfait actif");

        JPanel form = new JPanel(new GridLayout(0, 1, 6, 6));
        form.add(new JLabel("Votre prénom :"));
        form.add(champPrenom);
        form.add(new JLabel("Votre niveau de ski :"));
        form.add(comboNiv);
        form.add(checkForfait);

        int res = JOptionPane.showConfirmDialog(this, form, "Créer un compte Skieur", JOptionPane.OK_CANCEL_OPTION);
        if (res != JOptionPane.OK_OPTION) return;

        String prenom = champPrenom.getText().trim();
        if (prenom.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Le prénom est obligatoire.", "Erreur", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Skieur existant = GestionComptes.trouverSkieurParPrenom(station.getSkieurs(), prenom);
        if (existant != null) {
            JOptionPane.showMessageDialog(this, "Ce compte existe déjà ! Connexion automatique.");
            ouvrirInterfacePrincipale(false, existant);
            return;
        }

        Skieur nouveau = new Skieur(prochainIdSkieur++, prenom, (NiveauPiste) comboNiv.getSelectedItem(), checkForfait.isSelected());
        station.ajouterSkieur(nouveau);
        GestionComptes.sauvegarderSkieurs(station.getSkieurs());
        JOptionPane.showMessageDialog(this, "Compte créé et sauvegardé pour " + nouveau.getNom() + " !");
        ouvrirInterfacePrincipale(false, nouveau);
    }

    private void connexionCreateur() {
        if (GestionComptes.chargerMotsDePasseCreateurs().isEmpty()) {
            int rep = JOptionPane.showConfirmDialog(this,
                    "Aucun mot de passe créateur n'est encore enregistré. Voulez-vous en créer un maintenant ?",
                    "Premier accès créateur", JOptionPane.YES_NO_OPTION);
            if (rep == JOptionPane.YES_OPTION) creationCreateur();
            return;
        }

        JPasswordField champMdp = new JPasswordField();
        int res = JOptionPane.showConfirmDialog(this, champMdp, "Entrez votre mot de passe Créateur", JOptionPane.OK_CANCEL_OPTION);
        if (res != JOptionPane.OK_OPTION) return;

        String mdp = new String(champMdp.getPassword());
        if (GestionComptes.verifierMotDePasseCreateur(mdp)) {
            ouvrirInterfacePrincipale(true, null);
        } else {
            JOptionPane.showMessageDialog(this, "Mot de passe incorrect.", "Accès refusé", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void creationCreateur() {
        JPasswordField mdp1 = new JPasswordField();
        JPasswordField mdp2 = new JPasswordField();
        JPanel form = new JPanel(new GridLayout(0, 1, 6, 6));
        form.add(new JLabel("Choisissez votre mot de passe créateur définitif :"));
        form.add(mdp1);
        form.add(new JLabel("Confirmez le mot de passe :"));
        form.add(mdp2);

        int res = JOptionPane.showConfirmDialog(this, form, "Nouveau Créateur", JOptionPane.OK_CANCEL_OPTION);
        if (res != JOptionPane.OK_OPTION) return;

        String p1 = new String(mdp1.getPassword());
        String p2 = new String(mdp2.getPassword());
        if (p1.isEmpty() || !p1.equals(p2)) {
            JOptionPane.showMessageDialog(this, "Les mots de passe sont vides ou ne correspondent pas.", "Erreur", JOptionPane.ERROR_MESSAGE);
            return;
        }
        GestionComptes.ajouterMotDePasseCreateur(p1);
        JOptionPane.showMessageDialog(this, "Mot de passe créateur enregistré définitivement !");
        ouvrirInterfacePrincipale(true, null);
    }

    private void ouvrirInterfacePrincipale(boolean modeCreateur, Skieur skieur) {
        FenetrePrincipaleGUI fenetre = new FenetrePrincipaleGUI(station, modeCreateur, skieur);
        fenetre.setVisible(true);
        dispose();
    }
}