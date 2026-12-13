========================================================================
PROJET SNOWRIDE - GESTION D'UN DOMAINE SKIABLE (ECE ING2 - S1 2026-2027)
Équipe  Oscar LAMBRON, Laura COUELLAN, Margaux GOBERT
========================================================================

1. PRÉREQUIS
- Java JDK 17 ou supérieur (UTF-8).

2. COMPILATION (depuis la racine du projet)
   javac -encoding UTF-8 Main.java MainGUI.java TestSnowRide.java modele.java vue.java controleur.java

3. EXÉCUTION
- Application en mode Console (MVC de base) 
   java Main
- Extension Interface Graphique interactive (Swing - Carte interactive) 
   java MainGUI
- Suite automatisée des 38 tests du Plan de tests (Livrable 4) 
   java TestSnowRide

4. ACCÈS CRÉATEUR  GÉRANT PAR DÉFAUT
- Mot de passe enregistré dans datacreateurs.txt  1234
- Comptes skieurs pré-enregistrés (dataskieurs.txt)  Margaux, Oscar, Laura


5. JEUX DE DONNÉES DISPONIBLES (dossier data)
- datadomaine_fictif.txt                Domaine fictif de validation (6 lieux, 11 tronçons)
- datasaint_gervais_megeve.txt          Domaine réel de référence des tests (6 lieux, 12 tronçons)
- dataevasion_mont_blanc_complet.txt    Domaine réel intégral (24 lieux, 103 tronçons)

6. DOCUMENTATION
- Ouvrir javadocindex.html dans un navigateur web.
