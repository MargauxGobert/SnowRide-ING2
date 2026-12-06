package modele;

/**
 * Représente un service ou point d'intérêt hébergé par un lieu du domaine skiable.
 */
public class Service {
    private String nom;
    private CategorieService typeService;
    private String description;

    /**
     * Construit un service rattaché à un lieu.
     * @param nom nom du service
     * @param typeService catégorie du service
     * @param description description courte
     */
    public Service(String nom, CategorieService typeService, String description) {
        this.nom = nom;
        this.typeService = typeService;
        this.description = description;
    }

    public String getNom() {
        return nom;
    }

    public CategorieService getTypeService() {
        return typeService;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return nom + " (" + typeService + ")";
    }
}