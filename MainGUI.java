import java.io.File;
import javax.swing.*;
import modele.Station;
import vue.FenetreAccueilGUI;

public class MainGUI {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            Station station = new Station();
            String chemin = "data/evasion_mont_blanc_complet.txt";
            File fichier = new File(chemin);
            if (!fichier.exists()) {
                JOptionPane.showMessageDialog(null,
                        "Fichier introuvable : " + fichier.getAbsolutePath()
                                + "\nVérifiez qu'il est bien dans le dossier data/ avec ce nom exact.",
                        "Grand domaine manquant", JOptionPane.WARNING_MESSAGE);
                chemin = "data/saint_gervais_megeve.txt";
            }

            try {
                station.chargerDepuisFichier(chemin);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,
                        "Erreur lors du chargement de " + chemin + " :\n" + e.getMessage(),
                        "Erreur de chargement", JOptionPane.ERROR_MESSAGE);
                return;
            }

            new FenetreAccueilGUI(station).setVisible(true);
        });
    }
}