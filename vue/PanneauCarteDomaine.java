package vue;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.*;
import modele.*;

/**
 * Carte interactive du domaine skiable avec :
 * - Zoom / Dézoom fluide à la molette (centré sur le curseur) ou via boutons
 * - Déplacement libre (glisser-déposer à la souris)
 * - Tracé anti-chevauchement des pistes/remontées parallèles
 * - Survol des sommets ET des tronçons avec infobulle complète
 */
public class PanneauCarteDomaine extends JPanel {
    private static final double WORLD_W = 1900.0;
    private static final double WORLD_H = 1150.0;
    private static final double ZOOM_MIN = 0.35;
    private static final double ZOOM_MAX = 4.50;

    private DomaineSkiable domaine;
    private BufferedImage imageFondPlan;
    private ArrayList<Troncon> cheminSurligne = new ArrayList<>();
    private Set<Integer> idsInaccessibles = new HashSet<>();
    private Set<Integer> idsPieges = new HashSet<>();

    private Lieu lieuSelectionne;
    private Lieu lieuSurvole;
    private Troncon tronconSurvole;
    private Consumer<Lieu> onLieuClique;

    // État de la caméra (zoom & déplacement)
    private double zoom = 1.0;
    private double panX = 0.0;
    private double panY = 0.0;
    private boolean vueInitialisee = false;
    private Point dernierPointSouris;
    private boolean enDeplacement = false;

    // Options d'affichage
    private boolean afficherToutesEtiquettes = false;
    private boolean afficherPistes = true;
    private boolean afficherRemontees = true;

    // Courbes tracées lors du dernier repaint (pour détecter le survol d'une piste/remontée)
    private final Map<Troncon, QuadCurve2D> courbesVisibles = new LinkedHashMap<>();

    // Coordonnées normalisées (0..1) pour le grand domaine complet (20 sommets)
    // Coordonnées normalisées (0..1) pour le domaine intégral Évasion Mont-Blanc (24 sommets)
    private static final double[][] COORDS_EVASION_24 = {
            {0.35, 0.94}, // 0  : Gare du Fayet (580 m)
            {0.31, 0.84}, // 1  : Saint-Gervais Village (850 m)
            {0.34, 0.65}, // 2  : Le Bettex (1400 m)
            {0.44, 0.70}, // 3  : Monts Rosset (1360 m)
            {0.25, 0.54}, // 4  : Les Communailles (1450 m)
            {0.14, 0.69}, // 5  : Chattrix (1200 m)
            {0.06, 0.56}, // 6  : Saint-Nicolas Chef-Lieu (1180 m)
            {0.12, 0.39}, // 7  : Plateau de la Croix (1650 m)
            {0.22, 0.33}, // 8  : Croix du Christ (1860 m)
            {0.26, 0.17}, // 9  : Epaule du Mont Joly (2157 m)
            {0.36, 0.08}, // 10 : Mont Joly (2353 m)
            {0.45, 0.22}, // 11 : Mont Joux (1958 m)
            {0.51, 0.39}, // 12 : Mont d'Arbois (1840 m)
            {0.59, 0.31}, // 13 : Ideal 1850 (1850 m)
            {0.47, 0.52}, // 14 : Les Bosses (1620 m)
            {0.60, 0.55}, // 15 : Grand Vorasset (1540 m)
            {0.62, 0.81}, // 16 : La Princesse (1070 m)
            {0.68, 0.39}, // 17 : Radaz (1580 m)
            {0.74, 0.16}, // 18 : Cote 2000 (2014 m)
            {0.76, 0.69}, // 19 : Megeve Village (1113 m)
            {0.84, 0.63}, // 20 : Chamois (1120 m)
            {0.88, 0.49}, // 21 : Caboche (1520 m)
            {0.94, 0.34}, // 22 : Rochebrune (1754 m)
            {0.86, 0.19}  // 23 : L'Alpette (1871 m)
    };

    // Coordonnées pour Saint-Gervais / Megève référence Livrable 4 (6 sommets)
    private static final double[][] COORDS_SGM_6 = {
            {0.28, 0.84}, // 0 : Saint-Gervais Village
            {0.34, 0.60}, // 1 : Le Bettex
            {0.50, 0.38}, // 2 : Mont d'Arbois
            {0.44, 0.22}, // 3 : Mont Joux
            {0.34, 0.10}, // 4 : Mont Joly
            {0.78, 0.58}  // 5 : Megeve Bas
    };

    // Coordonnées pour le domaine fictif (6 sommets)
    private static final double[][] COORDS_FICTIF_6 = {
            {0.25, 0.72}, // 0 : Front de Neige
            {0.50, 0.45}, // 1 : Plateau Central
            {0.34, 0.16}, // 2 : Pic de l'Aigle
            {0.68, 0.22}, // 3 : Crete Nord
            {0.18, 0.88}, // 4 : Bas de Vallee
            {0.82, 0.38}  // 5 : Refuge Panorama
    };

    public PanneauCarteDomaine(DomaineSkiable domaine) {
        this.domaine = domaine;
        setBackground(StyleUI.BLEU_NUIT);
        setPreferredSize(new Dimension(780, 560));
        ToolTipManager.sharedInstance().setInitialDelay(120);
        chargerImagePlanParDefaut();

        // Zoom fluide à la molette centré sur la position du curseur
        addMouseWheelListener(e -> {
            double facteur = (e.getWheelRotation() < 0) ? 1.18 : (1.0 / 1.18);
            appliquerZoomAutourPoint(facteur, e.getX(), e.getY());
        });

        MouseAdapter souris = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dernierPointSouris = e.getPoint();
                enDeplacement = false;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (dernierPointSouris != null) {
                    int dx = e.getX() - dernierPointSouris.x;
                    int dy = e.getY() - dernierPointSouris.y;
                    if (Math.hypot(dx, dy) > 2) {
                        enDeplacement = true;
                        panX += dx;
                        panY += dy;
                        dernierPointSouris = e.getPoint();
                        setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                        repaint();
                    }
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                setCursor(Cursor.getDefaultCursor());
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (enDeplacement) return;
                if (e.getClickCount() == 2) {
                    appliquerZoomAutourPoint(1.4, e.getX(), e.getY());
                    return;
                }
                Lieu clique = trouverLieuProche(e.getX(), e.getY());
                if (clique != null) {
                    lieuSelectionne = clique;
                    repaint();
                    if (onLieuClique != null) {
                        onLieuClique.accept(clique);
                    }
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                Lieu nvLieu = trouverLieuProche(e.getX(), e.getY());
                Troncon nvTroncon = (nvLieu == null) ? trouverTronconProche(e.getX(), e.getY()) : null;

                if (nvLieu != lieuSurvole || nvTroncon != tronconSurvole) {
                    lieuSurvole = nvLieu;
                    tronconSurvole = nvTroncon;
                    if (nvLieu != null) {
                        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                        setToolTipText(formaterTooltipLieu(nvLieu));
                    } else if (nvTroncon != null) {
                        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                        setToolTipText(formaterTooltipTroncon(nvTroncon));
                    } else {
                        setCursor(Cursor.getDefaultCursor());
                        setToolTipText(null);
                    }
                    repaint();
                }
            }
        };
        addMouseListener(souris);
        addMouseMotionListener(souris);
    }

    // =========================================================================
    // CONTRÔLES DE NAVIGATION (ZOOM / PAN / FILTRES)
    // =========================================================================

    public void zoomer() {
        appliquerZoomAutourPoint(1.28, getWidth() / 2.0, getHeight() / 2.0);
    }

    public void dezoomer() {
        appliquerZoomAutourPoint(1.0 / 1.28, getWidth() / 2.0, getHeight() / 2.0);
    }

    public void reinitialiserVue() {
        vueInitialisee = false;
        calculerVueAjustee();
        repaint();
    }

    public void setAfficherToutesEtiquettes(boolean afficher) {
        this.afficherToutesEtiquettes = afficher;
        repaint();
    }

    public void setAfficherPistes(boolean afficher) {
        this.afficherPistes = afficher;
        repaint();
    }

    public void setAfficherRemontees(boolean afficher) {
        this.afficherRemontees = afficher;
        repaint();
    }

    private void appliquerZoomAutourPoint(double facteur, double sx, double sy) {
        double wx = (sx - panX) / zoom;
        double wy = (sy - panY) / zoom;
        double nouveauZoom = Math.max(ZOOM_MIN, Math.min(ZOOM_MAX, zoom * facteur));
        panX = sx - wx * nouveauZoom;
        panY = sy - wy * nouveauZoom;
        zoom = nouveauZoom;
        repaint();
    }

    private void calculerVueAjustee() {
        int w = getWidth();
        int h = getHeight() - 32; // réserve la barre de légende en bas
        if (w <= 0 || h <= 0) return;
        zoom = Math.min((w - 30.0) / WORLD_W, (h - 25.0) / WORLD_H);
        panX = (w - WORLD_W * zoom) / 2.0;
        panY = (h - WORLD_H * zoom) / 2.0;
        vueInitialisee = true;
    }

    // =========================================================================
    // DONNÉES & DIAGNOSTIC
    // =========================================================================

    public void setDomaine(DomaineSkiable domaine) {
        this.domaine = domaine;
        this.cheminSurligne = new ArrayList<>();
        this.lieuSelectionne = null;
        this.lieuSurvole = null;
        this.tronconSurvole = null;
        actualiserDiagnosticConnexite();
        reinitialiserVue();
    }

    public void setOnLieuClique(Consumer<Lieu> listener) {
        this.onLieuClique = listener;
    }

    public void setCheminSurligne(ArrayList<Troncon> chemin) {
        this.cheminSurligne = (chemin != null) ? new ArrayList<>(chemin) : new ArrayList<>();
        repaint();
    }

    public void actualiserDiagnosticConnexite() {
        idsInaccessibles.clear();
        idsPieges.clear();
        if (domaine != null && domaine.getOrdre() > 0) {
            Lieu racine = domaine.getLieu(0);
            for (Lieu l : domaine.chercherSommetsInaccessibles(racine)) idsInaccessibles.add(l.getId());
            for (Lieu l : domaine.chercherSommetsPieges(racine)) idsPieges.add(l.getId());
        }
        repaint();
    }

    public void chargerImagePlanParDefaut() {
        String[] candidats = {
                "data/images/plan_saint_gervais.png",
                "data/images/plan_saint_gervais.jpg",
                "data/images/plan_saint_gervais.jpeg"
        };
        for (String chemin : candidats) {
            File f = new File(chemin);
            if (f.exists()) {
                chargerImagePlan(f);
                return;
            }
        }
    }

    public boolean chargerImagePlan(File fichier) {
        try {
            BufferedImage img = ImageIO.read(fichier);
            if (img != null) {
                this.imageFondPlan = img;
                repaint();
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private boolean estSaintGervais6() {
        return domaine != null && domaine.getOrdre() == 6
                && domaine.getLieu(0) != null
                && domaine.getLieu(0).getNom().toLowerCase().contains("saint-gervais");
    }

    private Point getPositionEcran(Lieu lieu) {
        double nx, ny;
        int id = lieu.getId();

        if (domaine.getOrdre() == 24 && id < COORDS_EVASION_24.length) {
            nx = COORDS_EVASION_24[id][0];
            ny = COORDS_EVASION_24[id][1];
        } else if (estSaintGervais6() && id < COORDS_SGM_6.length) {
            nx = COORDS_SGM_6[id][0];
            ny = COORDS_SGM_6[id][1];
        } else if (domaine.getOrdre() == 6 && id < COORDS_FICTIF_6.length) {
            nx = COORDS_FICTIF_6[id][0];
            ny = COORDS_FICTIF_6[id][1];
        } else {
            int minAlt = Integer.MAX_VALUE, maxAlt = Integer.MIN_VALUE;
            for (Lieu l : domaine.getSommets()) {
                minAlt = Math.min(minAlt, l.getAltitude());
                maxAlt = Math.max(maxAlt, l.getAltitude());
            }
            ny = (maxAlt > minAlt) ? 0.10 + 0.80 * (1.0 - (double) (lieu.getAltitude() - minAlt) / (maxAlt - minAlt)) : 0.5;
            nx = (domaine.getOrdre() > 1) ? 0.08 + 0.84 * ((double) id / (domaine.getOrdre() - 1)) : 0.5;
        }

        double wx = nx * WORLD_W;
        double wy = ny * WORLD_H;
        return new Point((int) Math.round(wx * zoom + panX), (int) Math.round(wy * zoom + panY));
    }

    private Lieu trouverLieuProche(int mx, int my) {
        if (domaine == null) return null;
        for (Lieu l : domaine.getSommets()) {
            Point p = getPositionEcran(l);
            if (p.distance(mx, my) <= 20) {
                return l;
            }
        }
        return null;
    }

    private Troncon trouverTronconProche(int mx, int my) {
        Troncon meilleur = null;
        double minDist = 11.0;
        for (Map.Entry<Troncon, QuadCurve2D> entry : courbesVisibles.entrySet()) {
            QuadCurve2D c = entry.getValue();
            double d = distancePointCourbe(mx, my, c);
            if (d < minDist) {
                minDist = d;
                meilleur = entry.getKey();
            }
        }
        return meilleur;
    }

    private double distancePointCourbe(double mx, double my, QuadCurve2D c) {
        double min = Double.MAX_VALUE;
        for (int i = 1; i <= 15; i++) {
            double t = i / 16.0;
            double omt = 1.0 - t;
            double x = omt * omt * c.getX1() + 2 * omt * t * c.getCtrlX() + t * t * c.getX2();
            double y = omt * omt * c.getY1() + 2 * omt * t * c.getCtrlY() + t * t * c.getY2();
            double d = Math.hypot(mx - x, my - y);
            if (d < min) min = d;
        }
        return min;
    }

    private String formaterTooltipLieu(Lieu l) {
        StringBuilder sb = new StringBuilder("<html><b>[" + l.getId() + "] " + l.getNom()
                + "</b> (" + l.getAltitude() + " m)<br>");
        sb.append("Départs : ").append(l.getArcsSortants().size())
                .append(" | Arrivées : ").append(l.getArcsEntrants().size()).append("<br>");
        sb.append("Services : ");
        if (l.getServices().isEmpty()) {
            sb.append("Aucun");
        } else {
            for (int i = 0; i < l.getServices().size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(l.getServices().get(i).getTypeService());
            }
        }
        sb.append("</html>");
        return sb.toString();
    }

    private String formaterTooltipTroncon(Troncon t) {
        StringBuilder sb = new StringBuilder("<html><b>" + t.getNom() + "</b> (#" + t.getId() + ")<br>");
        sb.append(t.getDepart().getNom()).append(" → ").append(t.getArrivee().getNom()).append("<br>");
        if (t instanceof Piste p) {
            sb.append("Piste ").append(p.getDifficulte()).append(" (").append(p.getTypePiste()).append(")<br>");
            sb.append("Dénivelé : ").append(p.getDenivele()).append(" m<br>");
        } else if (t instanceof RemonteeMecanique r) {
            sb.append("Remontée : ").append(r.getTypeRemontee()).append("<br>");
            sb.append(String.format("Capacité : %d/%d sk/h (%.0f%%)<br>",
                    r.getFluxEstime(), r.getCapaciteHoraire(), r.calculerTauxSaturation() * 100.0));
        }
        sb.append(String.format("Distance : %.1f km | Temps réel : %.1f min<br>",
                t.getLongueurKm(), t.calculerTempsReel()));
        sb.append("Affluence : ").append(t.getAffluence())
                .append(" | État : <b>").append(t.isEtatOuvert() ? "OUVERT" : "FERMÉ").append("</b></html>");
        return sb.toString();
    }

    // =========================================================================
    // RENDU GRAPHIQUE (GRAPHICS2D)
    // =========================================================================

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (!vueInitialisee && getWidth() > 0 && getHeight() > 0) {
            calculerVueAjustee();
        }

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        dessinerFond(g2);
        courbesVisibles.clear();
        if (domaine != null && domaine.getOrdre() > 0) {
            dessinerArcs(g2);
            dessinerSommets(g2);
        }
        dessinerBadgeZoom(g2);
        dessinerLegende(g2);
        g2.dispose();
    }

    private void dessinerFond(Graphics2D g2) {
        int w = getWidth();
        int h = getHeight();

        if (imageFondPlan != null && (domaine.getOrdre() == 24 || estSaintGervais6())) {
            int ix = (int) Math.round(panX);
            int iy = (int) Math.round(panY);
            int iw = (int) Math.round(WORLD_W * zoom);
            int ih = (int) Math.round(WORLD_H * zoom);
            g2.drawImage(imageFondPlan, ix, iy, iw, ih, null);
            g2.setColor(new Color(12, 24, 42, 65));
            g2.fillRect(0, 0, w, h);
        } else {
            GradientPaint ciel = new GradientPaint(0, 0, new Color(18, 52, 98), 0, h, new Color(188, 218, 244));
            g2.setPaint(ciel);
            g2.fillRect(0, 0, w, h);

            Polygon m1 = new Polygon(new int[]{0, w / 4, w / 2}, new int[]{h, h / 4, h}, 3);
            g2.setColor(new Color(225, 238, 250, 155));
            g2.fillPolygon(m1);
            Polygon m2 = new Polygon(new int[]{w / 3, (int) (w * 0.62), w}, new int[]{h, h / 5, h}, 3);
            g2.setColor(new Color(242, 248, 255, 185));
            g2.fillPolygon(m2);
            Polygon m3 = new Polygon(new int[]{(int) (w * 0.58), (int) (w * 0.86), w + 50}, new int[]{h, h / 3, h}, 3);
            g2.setColor(new Color(210, 228, 246, 165));
            g2.fillPolygon(m3);
        }
    }

    private void dessinerArcs(Graphics2D g2) {
        Map<String, ArrayList<Troncon>> groupes = new LinkedHashMap<>();
        for (Troncon t : domaine.getTroncons()) {
            boolean estPiste = t instanceof Piste;
            if (estPiste && !afficherPistes && !cheminSurligne.contains(t)) continue;
            if (!estPiste && !afficherRemontees && !cheminSurligne.contains(t)) continue;

            int a = Math.min(t.getDepart().getId(), t.getArrivee().getId());
            int b = Math.max(t.getDepart().getId(), t.getArrivee().getId());
            groupes.computeIfAbsent(a + "-" + b, k -> new ArrayList<>()).add(t);
        }

        // Deux passes : les courbes d'abord, puis les étiquettes au-dessus pour une lisibilité parfaite
        ArrayList<Runnable> etiquettesADessiner = new ArrayList<>();

        for (ArrayList<Troncon> liste : groupes.values()) {
            int nb = liste.size();
            for (int i = 0; i < nb; i++) {
                Troncon t = liste.get(i);
                double ecartBase = Math.max(30.0, 28.0 * zoom);
                double courbure = (i - (nb - 1) / 2.0) * ecartBase;
                if (nb == 2 && Math.abs(courbure) < 22) courbure = (i == 0 ? -26 : 26);

                // Décalage de la position de l'étiquette le long de la courbe (évite tout chevauchement)
                double posT = (nb == 1) ? 0.50 : 0.36 + 0.28 * ((double) i / (nb - 1));
                Runnable etq = dessinerUnArc(g2, t, courbure, posT);
                if (etq != null) etiquettesADessiner.add(etq);
            }
        }

        for (Runnable r : etiquettesADessiner) {
            r.run();
        }
    }

    private Runnable dessinerUnArc(Graphics2D g2, Troncon t, double courbure, double posT) {
        Point p1 = getPositionEcran(t.getDepart());
        Point p2 = getPositionEcran(t.getArrivee());

        double dx = p2.x - p1.x;
        double dy = p2.y - p1.y;
        double len = Math.hypot(dx, dy);
        if (len < 1) return null;

        // Pour garder une courbure symétrique même si deux arcs vont en sens inverses
        boolean inverse = t.getDepart().getId() > t.getArrivee().getId();
        double nx = (inverse ? dy : -dy) / len;
        double ny = (inverse ? -dx : dx) / len;
        double cx = (p1.x + p2.x) / 2.0 + nx * courbure;
        double cy = (p1.y + p2.y) / 2.0 + ny * courbure;

        QuadCurve2D courbe = new QuadCurve2D.Double(p1.x, p1.y, cx, cy, p2.x, p2.y);
        courbesVisibles.put(t, courbe);

        boolean dansChemin = cheminSurligne.contains(t);
        boolean survole = (t == tronconSurvole);
        boolean sature = (t instanceof RemonteeMecanique)
                && t.isEtatOuvert()
                && ((RemonteeMecanique) t).calculerTauxSaturation() >= 0.85;

        if (dansChemin) {
            g2.setColor(new Color(255, 210, 40, 225));
            g2.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(courbe);
        } else if (survole) {
            g2.setColor(new Color(255, 255, 255, 200));
            g2.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(courbe);
        } else if (sature) {
            g2.setColor(new Color(255, 65, 54, 145));
            g2.setStroke(new BasicStroke(7.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(courbe);
        }

        Color couleur = couleurTroncon(t);
        if (!t.isEtatOuvert()) {
            g2.setColor(new Color(185, 35, 35, 165));
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10f, new float[]{4f, 6f}, 0f));
        } else if (t instanceof RemonteeMecanique) {
            g2.setColor(dansChemin ? StyleUI.BLEU_NUIT : couleur);
            g2.setStroke(new BasicStroke(dansChemin || survole ? 3.5f : 2.3f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND, 10f, new float[]{8f, 5f}, 0f));
        } else {
            g2.setColor(couleur);
            g2.setStroke(new BasicStroke(dansChemin || survole ? 4.2f : 2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        }
        g2.draw(courbe);

        // Flèche directionnelle au milieu (t = 0.5)
        double fx = 0.25 * p1.x + 0.5 * cx + 0.25 * p2.x;
        double fy = 0.25 * p1.y + 0.5 * cy + 0.25 * p2.y;
        double angle = Math.atan2(p2.y - p1.y, p2.x - p1.x);
        dessinerFleche(g2, fx, fy, angle, dansChemin ? StyleUI.BLEU_NUIT : (t.isEtatOuvert() ? couleur : Color.RED));

        // Conditions d'affichage de l'étiquette :
        // - toujours si case "Tous les noms" cochée ou zoom fort (>= 1.45x)
        // - ou si itinéraire, survol, fermé, goulot, ou lié au sommet survolé/sélectionné
        boolean lieSommet = (lieuSurvole != null && (t.getDepart().getId() == lieuSurvole.getId() || t.getArrivee().getId() == lieuSurvole.getId()))
                || (lieuSelectionne != null && (t.getDepart().getId() == lieuSelectionne.getId() || t.getArrivee().getId() == lieuSelectionne.getId()));
        boolean montrer = afficherToutesEtiquettes || zoom >= 1.45 || dansChemin || survole
                || !t.isEtatOuvert() || sature || lieSommet;
        if (!montrer) return null;

        double omt = 1.0 - posT;
        double lxCentre = omt * omt * p1.x + 2 * omt * posT * cx + posT * posT * p2.x;
        double lyCentre = omt * omt * p1.y + 2 * omt * posT * cy + posT * posT * p2.y;

        String label = t.getNom();
        if (!t.isEtatOuvert()) {
            label += " [FERMÉ]";
        } else if (t instanceof RemonteeMecanique r) {
            int pct = (int) Math.round(r.calculerTauxSaturation() * 100.0);
            if (pct >= 85) label += " (" + pct + "%)";
        }
        final String texteFinal = label;

        return () -> {
            g2.setFont(new Font("Segoe UI", (dansChemin || sature || survole) ? Font.BOLD : Font.PLAIN, 10));
            FontMetrics fm = g2.getFontMetrics();
            int lw = fm.stringWidth(texteFinal) + 8;
            int lh = fm.getHeight();
            int lx = (int) lxCentre - lw / 2;
            int ly = (int) lyCentre - lh / 2 - 8;

            g2.setColor(dansChemin ? new Color(255, 245, 195, 245)
                    : (sature ? new Color(255, 228, 228, 245)
                    : (survole ? new Color(230, 244, 255, 248) : new Color(255, 255, 255, 225))));
            g2.fillRoundRect(lx, ly, lw, lh, 8, 8);
            g2.setColor(new Color(0, 0, 0, 45));
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(lx, ly, lw, lh, 8, 8);
            g2.setColor(sature ? StyleUI.PISTE_ROUGE : StyleUI.BLEU_NUIT);
            g2.drawString(texteFinal, lx + 4, ly + fm.getAscent());
        };
    }

    private void dessinerFleche(Graphics2D g2, double x, double y, double angle, Color c) {
        int taille = 7;
        Path2D fleche = new Path2D.Double();
        fleche.moveTo(x + taille * Math.cos(angle), y + taille * Math.sin(angle));
        fleche.lineTo(x - taille * Math.cos(angle - Math.PI / 6), y - taille * Math.sin(angle - Math.PI / 6));
        fleche.lineTo(x - taille * Math.cos(angle + Math.PI / 6), y - taille * Math.sin(angle + Math.PI / 6));
        fleche.closePath();
        g2.setColor(c);
        g2.fill(fleche);
    }

    private Color couleurTroncon(Troncon t) {
        if (t instanceof RemonteeMecanique) return StyleUI.REMONTEE;
        Piste p = (Piste) t;
        return switch (p.getDifficulte()) {
            case VERTE -> StyleUI.PISTE_VERTE;
            case BLEUE -> StyleUI.PISTE_BLEUE;
            case ROUGE -> StyleUI.PISTE_ROUGE;
            case NOIRE -> StyleUI.PISTE_NOIRE;
        };
    }

    private void dessinerSommets(Graphics2D g2) {
        for (Lieu l : domaine.getSommets()) {
            Point p = getPositionEcran(l);
            boolean sel = (lieuSelectionne != null && lieuSelectionne.getId() == l.getId());
            boolean hov = (lieuSurvole != null && lieuSurvole.getId() == l.getId());
            boolean inacc = idsInaccessibles.contains(l.getId());
            boolean piege = idsPieges.contains(l.getId());

            int r = (sel || hov) ? 16 : 13;

            g2.setColor(new Color(0, 0, 0, 75));
            g2.fillOval(p.x - r + 2, p.y - r + 3, 2 * r, 2 * r);

            Color fondNoeud = StyleUI.BLEU_ALPIN;
            if (inacc) fondNoeud = Color.GRAY;
            else if (piege) fondNoeud = StyleUI.ALERTE_ORANGE;
            else if (sel) fondNoeud = StyleUI.ACCENT_OR;

            g2.setColor(fondNoeud);
            g2.fillOval(p.x - r, p.y - r, 2 * r, 2 * r);

            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(sel ? 2.8f : 2.0f));
            g2.drawOval(p.x - r, p.y - r, 2 * r, 2 * r);

            g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
            String idTxt = String.valueOf(l.getId());
            FontMetrics fmId = g2.getFontMetrics();
            g2.drawString(idTxt, p.x - fmId.stringWidth(idTxt) / 2, p.y + fmId.getAscent() / 2 - 2);

            String etiquette = l.getNom() + " (" + l.getAltitude() + "m)";
            if (inacc) etiquette += " [ISOLÉ]";
            else if (piege) etiquette += " [PIÈGE]";

            g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
            FontMetrics fm = g2.getFontMetrics();
            int ew = fm.stringWidth(etiquette) + 10;
            int eh = fm.getHeight() + 2;
            int ex = p.x - ew / 2;
            int ey = p.y + r + 4;

            g2.setColor(new Color(15, 32, 58, 225));
            g2.fillRoundRect(ex, ey, ew, eh, 9, 9);
            g2.setColor(piege ? new Color(255, 195, 110) : Color.WHITE);
            g2.drawString(etiquette, ex + 5, ey + fm.getAscent() + 1);
        }
    }

    private void dessinerBadgeZoom(Graphics2D g2) {
        String info = String.format("Zoom : %d%%  |  Molette : zoomer  •  Glisser : déplacer",
                (int) Math.round(zoom * 100.0));
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        FontMetrics fm = g2.getFontMetrics();
        int bw = fm.stringWidth(info) + 16;
        int bh = 24;
        int bx = 12;
        int by = 12;
        g2.setColor(new Color(15, 32, 58, 195));
        g2.fillRoundRect(bx, by, bw, bh, 12, 12);
        g2.setColor(Color.WHITE);
        g2.drawString(info, bx + 8, by + 16);
    }

    private void dessinerLegende(Graphics2D g2) {
        int h = getHeight();
        int barH = 30;
        g2.setColor(new Color(15, 32, 58, 215));
        g2.fillRect(0, h - barH, getWidth(), barH);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        int x = 14;
        int y = h - 10;

        x = dessinerItemLegende(g2, x, y, StyleUI.PISTE_VERTE, "Verte");
        x = dessinerItemLegende(g2, x, y, StyleUI.PISTE_BLEUE, "Bleue");
        x = dessinerItemLegende(g2, x, y, StyleUI.PISTE_ROUGE, "Rouge");
        x = dessinerItemLegende(g2, x, y, StyleUI.PISTE_NOIRE, "Noire");
        x = dessinerItemLegende(g2, x, y, StyleUI.REMONTEE, "Remontée");
        x = dessinerItemLegende(g2, x, y, StyleUI.ACCENT_OR, "Itinéraire");
        dessinerItemLegende(g2, x, y, StyleUI.ALERTE_ORANGE, "Piège / Alerte");
    }

    private int dessinerItemLegende(Graphics2D g2, int x, int y, Color c, String texte) {
        g2.setColor(c);
        g2.fillOval(x, y - 9, 10, 10);
        g2.setColor(Color.WHITE);
        g2.drawString(texte, x + 14, y);
        return x + 14 + g2.getFontMetrics().stringWidth(texte) + 14;
    }
}