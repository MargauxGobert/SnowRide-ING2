import controleur.SnowRideController;
import java.io.IOException;
import modele.Station;
import vue.VueConsole;

/**
 * Point d'entrée principal de l'application console SnowRide.
 */
public class Main {
    public static void main(String[] args) {
        Station station = new Station();
        VueConsole vue = new VueConsole();
        String fichierDefaut = "data/saint_gervais_megeve.txt";

        try {
            station.chargerDepuisFichier(fichierDefaut);
            vue.afficherMessage("[OK] Domaine par défaut chargé : " + station.getNom());
        } catch (IOException | IllegalArgumentException e) {
            vue.afficherMessage("[Avertissement] Impossible de charger " + fichierDefaut + " : " + e.getMessage());
            vue.afficherMessage("Utilisez l'option de chargement de domaine dans le menu créateur.");
        }

        SnowRideController controller = new SnowRideController(station, vue);
        controller.lancerMenuPrincipal();
    }
}