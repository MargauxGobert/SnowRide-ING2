PROJET SNOWRIDE - GESTION D'UN DOMAINE SKIABLE (ECE ING2 - S1 2026-2027)
Équipe : Oscar LAMBRON, Laura COUELLAN, Margaux GOBERT

Présentation
Application Java de gestion d'un domaine skiable modélisée avec un graphe orienté et pondéré (pistes, remontées mécaniques, itinéraires, affluence, saturation, suivi des sorties et gestion des comptes), organisée en MVC (modele, controleur, vue).

- PRÉREQUIS

Java JDK 17 ou supérieur (encodage UTF-8).

IntelliJ IDEA ou un terminal avec les commandes javac et java.

- COMPILATION (depuis la racine du projet)

javac -encoding UTF-8 -d out Main.java MainGUI.java TestSnowRide.java modele/.java controleur/.java vue/*.java

- EXÉCUTION

Mode console (MVC de base) : java -cp out Main

Interface graphique interactive (Swing / carte) : java -cp out MainGUI

Suite des 38 tests automatisés : java -cp out TestSnowRide

- ACCÈS CRÉATEUR / GÉRANT ET COMPTES

Mot de passe créateur par défaut (dans data/createurs.txt) : 1234 (ou création d'un mot de passe définitif au premier lancement).

Comptes skieurs (dans data/skieurs.txt) : profils enregistrés (dont Margaux, Oscar, Laura) et création automatique de nouveaux comptes.

- JEUX DE DONNÉES (dossier data/)

data/domaine_fictif.txt : domaine fictif de test (6 lieux, 11 tronçons).

data/saint_gervais_megeve.txt : domaine réel de référence utilisé pour les tests (6 lieux, 12 tronçons).

data/evasion_mont_blanc_complet.txt : grand domaine réel complet (24 lieux, 103 tronçons).

- DOCUMENTATION

Ouvrir javadoc/index.html dans un navigateur web si la Javadoc a été générée.
