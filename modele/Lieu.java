package modele;

import java.util.ArrayList;

/**
 * Représente un sommet (lieu / carrefour) du multigraphe du domaine skiable.
 * Stocke ses listes d'adjacence bidirectionnelles (arcs sortants et entrants) ainsi que ses services.
 */
public class Lieu {
    private int id;
    private String nom;
    private int altitude;
    private ArrayList<Troncon> arcsSortants;
    private ArrayList<Troncon> arcsEntrants;
    private ArrayList<Service> services;

    /**
     * Construit un lieu du domaine skiable.
     * @param id identifiant unique (index de 0 à n-1)
     * @param nom nom du lieu
     * @param altitude altitude en mètres
     */
    public Lieu(int id, String nom, int altitude) {
        if (id < 0 || altitude < 0) {
            throw new IllegalArgumentException("Identifiant ou altitude invalide pour le lieu " + nom);
        }
        this.id = id;
        this.nom = nom;
        this.altitude = altitude;
        this.arcsSortants = new ArrayList<>();
        this.arcsEntrants = new ArrayList<>();
        this.services = new ArrayList<>();
    }

    public void ajouterArcSortant(Troncon t) {
        if (t != null && !arcsSortants.contains(t)) {
            arcsSortants.add(t);
        }
    }

    public void ajouterArcEntrant(Troncon t) {
        if (t != null && !arcsEntrants.contains(t)) {
            arcsEntrants.add(t);
        }
    }

    public void ajouterService(Service s) {
        if (s != null) {
            services.add(s);
        }
    }

    /**
     * Indique si le lieu héberge au moins un service de la catégorie demandée.
     * @param type catégorie recherchée
     * @return true si le service est présent sur ce lieu
     */
    public boolean possedeService(CategorieService type) {
        for (Service s : services) {
            if (s.getTypeService() == type) {
                return true;
            }
        }
        return false;
    }

    public int getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public int getAltitude() {
        return altitude;
    }

    public ArrayList<Troncon> getArcsSortants() {
        return arcsSortants;
    }

    public ArrayList<Troncon> getArcsEntrants() {
        return arcsEntrants;
    }

    public ArrayList<Service> getServices() {
        return services;
    }

    @Override
    public String toString() {
        return "[" + id + "] " + nom + " (" + altitude + " m)";
    }
}