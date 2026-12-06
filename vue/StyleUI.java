package vue;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Centralise la charte graphique moderne "Alpine" de SnowRide
 * (couleurs, polices, boutons arrondis avec effet de survol et cartes).
 */
public class StyleUI {
    public static final Color BLEU_NUIT = new Color(15, 32, 58);
    public static final Color BLEU_ALPIN = new Color(30, 107, 179);
    public static final Color BLEU_CLAIR = new Color(235, 244, 252);
    public static final Color FOND_APP = new Color(243, 246, 250);
    public static final Color BLANC = Color.WHITE;
    public static final Color TEXTE_PRINCIPAL = new Color(25, 35, 50);
    public static final Color TEXTE_SECONDAIRE = new Color(95, 110, 130);
    public static final Color BORDURE = new Color(216, 224, 234);

    // Couleurs métier (pistes & statuts)
    public static final Color PISTE_VERTE = new Color(34, 160, 80);
    public static final Color PISTE_BLEUE = new Color(26, 127, 218);
    public static final Color PISTE_ROUGE = new Color(217, 45, 55);
    public static final Color PISTE_NOIRE = new Color(30, 35, 42);
    public static final Color REMONTEE = new Color(80, 95, 115);
    public static final Color ACCENT_OR = new Color(245, 166, 35);
    public static final Color ALERTE_ORANGE = new Color(230, 115, 0);
    public static final Color SUCCES = new Color(28, 155, 92);

    public static final Font FONT_TITRE = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font FONT_SOUS_TITRE = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_TEXTE = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_PETIT = new Font("Segoe UI", Font.PLAIN, 11);

    /**
     * Crée un bouton arrondi moderne avec effet au survol (compatible Windows/Mac/Linux).
     */
    public static JButton creerBouton(String texte, Color fond, Color texteCouleur) {
        JButton btn = new JButton(texte) {
            private Color couleurCourante = fond;

            {
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        if (isEnabled()) {
                            couleurCourante = fond.darker();
                            repaint();
                        }
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        couleurCourante = fond;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isEnabled() ? couleurCourante : Color.LIGHT_GRAY);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setForeground(texteCouleur);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(9, 16, 9, 16));
        return btn;
    }

    /**
     * Crée un panneau blanc façon "carte" avec bordure douce.
     */
    public static JPanel creerCarte(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setBackground(BLANC);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDURE, 1, true),
                new EmptyBorder(12, 14, 12, 14)
        ));
        return p;
    }

    public static JLabel creerTitreSection(String texte) {
        JLabel lbl = new JLabel(texte);
        lbl.setFont(FONT_SOUS_TITRE);
        lbl.setForeground(BLEU_NUIT);
        return lbl;
    }
}