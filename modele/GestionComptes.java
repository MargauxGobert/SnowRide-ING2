package modele;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;

/**
 * Gère la persistance (chargement et sauvegarde dans des fichiers texte)
 * des comptes skieurs et des mots de passe créateurs.
 */
public class GestionComptes {
    private static final String FICHIER_SKIEURS = "data/skieurs.txt";
    private static final String FICHIER_CREATEURS = "data/createurs.txt";

    /**
     * Charge les comptes skieurs sauvegardés dans data/skieurs.txt.
     * Format d'une ligne : id;prenom;niveauTechnique;forfaitActif
     */
    public static ArrayList<Skieur> chargerSkieurs() {
        ArrayList<Skieur> skieurs = new ArrayList<>();
        File fichier = new File(FICHIER_SKIEURS);
        if (!fichier.exists()) {
            return skieurs;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(fichier))) {
            String ligne;
            while ((ligne = br.readLine()) != null) {
                ligne = ligne.trim();
                if (ligne.isEmpty()) continue;
                String[] parts = ligne.split(";");
                if (parts.length >= 4) {
                    int id = Integer.parseInt(parts[0].trim());
                    String prenom = parts[1].trim();
                    NiveauPiste niveau = NiveauPiste.valueOf(parts[2].trim().toUpperCase());
                    boolean forfait = Boolean.parseBoolean(parts[3].trim());
                    skieurs.add(new Skieur(id, prenom, niveau, forfait));
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            System.out.println("[Avertissement] Erreur lors du chargement des skieurs : " + e.getMessage());
        }
        return skieurs;
    }

    /**
     * Sauvegarde la liste complète des skieurs dans data/skieurs.txt.
     */
    public static void sauvegarderSkieurs(ArrayList<Skieur> skieurs) {
        creerDossierDataSiAbsent();
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(FICHIER_SKIEURS))) {
            for (Skieur s : skieurs) {
                bw.write(s.getId() + ";" + s.getNom() + ";"
                        + s.getNiveauTechnique().name() + ";" + s.isForfaitActif());
                bw.newLine();
            }
        } catch (IOException e) {
            System.out.println("[Erreur] Impossible de sauvegarder les comptes skieurs : " + e.getMessage());
        }
    }

    /**
     * Recherche un skieur par son prénom (insensible à la casse).
     */
    public static Skieur trouverSkieurParPrenom(ArrayList<Skieur> skieurs, String prenom) {
        for (Skieur s : skieurs) {
            if (s.getNom().equalsIgnoreCase(prenom.trim())) {
                return s;
            }
        }
        return null;
    }

    /**
     * Charge tous les mots de passe créateurs enregistrés dans data/createurs.txt.
     */
    public static ArrayList<String> chargerMotsDePasseCreateurs() {
        ArrayList<String> motsDePasse = new ArrayList<>();
        File fichier = new File(FICHIER_CREATEURS);
        if (!fichier.exists()) {
            return motsDePasse;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(fichier))) {
            String ligne;
            while ((ligne = br.readLine()) != null) {
                ligne = ligne.trim();
                if (!ligne.isEmpty()) {
                    motsDePasse.add(ligne);
                }
            }
        } catch (IOException e) {
            System.out.println("[Avertissement] Erreur lors du chargement des accès créateurs : " + e.getMessage());
        }
        return motsDePasse;
    }

    /**
     * Enregistre un nouveau mot de passe créateur définitif dans data/createurs.txt.
     */
    public static void ajouterMotDePasseCreateur(String motDePasse) {
        creerDossierDataSiAbsent();
        ArrayList<String> existants = chargerMotsDePasseCreateurs();
        if (!existants.contains(motDePasse)) {
            existants.add(motDePasse);
        }
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(FICHIER_CREATEURS))) {
            for (String mdp : existants) {
                bw.write(mdp);
                bw.newLine();
            }
        } catch (IOException e) {
            System.out.println("[Erreur] Impossible de sauvegarder le mot de passe créateur : " + e.getMessage());
        }
    }

    /**
     * Vérifie si le mot de passe saisi correspond à un mot de passe créateur sauvegardé.
     */
    public static boolean verifierMotDePasseCreateur(String motDePasse) {
        return chargerMotsDePasseCreateurs().contains(motDePasse);
    }

    private static void creerDossierDataSiAbsent() {
        File dossier = new File("data");
        if (!dossier.exists()) {
            dossier.mkdirs();
        }
    }
}