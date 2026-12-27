package voyage.ui.console;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.InputMismatchException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Scanner;

import voyage.algo.SolveurAmeliore;
import voyage.appli.Session;
import voyage.io.FormatFichierException;
import voyage.modele.Groupe;
import voyage.modele.Personne;

/**
 * Interface textuelle du programme : menus, saisies clavier et affichage des erreurs.
 */
public class MenuConsole {

    private final Scanner scanner;
    private final PrintStream sortie;
    private String cheminFichierCourant;
    private static final String DOSSIER_SAUVEGARDE_DEFAUT = "sorties";

    public MenuConsole() {
        this(new Scanner(System.in), System.out);
    }

    public MenuConsole(Scanner scanner, PrintStream sortie) {
        this.scanner = scanner;
        this.sortie = sortie;
    }

    /**
     * Point d'entrée de la console : 0 argument = mode manuel, 1 argument = mode fichier.
     *
     * @param args arguments de la ligne de commande
     * @return 0 en cas de sortie normale, 1 en cas d'erreur fatale
     */
    public int demarrer(String[] args) {
        if (args.length > 1) {
            afficherErreur("Un seul argument est attendu : le chemin du fichier de groupe.");
            return 1;
        }
        if (args.length == 1) {
            return demarrerAvecFichier(args[0]);
        }
        return demarrerManuel();
    }

    public int demarrerAvecFichier(String cheminFichier) {
        this.cheminFichierCourant = cheminFichier;
        try {
            Session session = Session.depuisFichier(cheminFichier);
            sortie.println("Groupe chargé : " + session.getGroupe().getNbPersonnes()
                    + " personne(s) et " + session.getGroupe().getNbChambres() + " chambre(s).");
            return boucleMenuPrincipal(session);
        } catch (FileNotFoundException e) {
            afficherErreur("Le fichier « " + cheminFichier + " » est introuvable.");
            return 1;
        } catch (FormatFichierException e) {
            afficherErreur("Le fichier n'est pas valide : " + e.getMessage());
            return 1;
        } catch (IOException e) {
            afficherErreur("Erreur de lecture du fichier : " + e.getMessage());
            return 1;
        } catch (IllegalArgumentException | IllegalStateException e) {
            afficherErreur(e.getMessage());
            return 1;
        }
    }

    public int demarrerManuel() {
        this.cheminFichierCourant = null;
        Integer n = demanderN();
        if (n == null) {
            return 0;
        }

        Groupe groupe = new Groupe();
        for (int i = 0; i < n; i++) {
            groupe.ajouterPersonne(String.valueOf((char) ('A' + i)));
            groupe.ajouterChambre(String.valueOf(i + 1));
        }

        if (!configurerManuellement(groupe)) {
            return 0;
        }

        SolveurAmeliore solveur = new SolveurAmeliore(20, 2_000_000_000L / ((long) n * n), new Random(42L));
        Session session = new Session(groupe, solveur, null);
        session.initialiserAffectationNaive();

        sortie.println("Affectation initiale :");
        afficherAffectationLignes(session);
        sortie.println("Nombre de personnes jalouses : " + session.getCout());

        return boucleMenuManuel(session);
    }

    private Integer demanderN() {
        while (true) {
            sortie.print("Nombre de personnes / chambres (1 à 26) : ");
            Integer n = lireEntier();
            if (n == null) {
                return null;
            }
            if (n >= 1 && n <= 26) {
                return n;
            }
            afficherErreur("Le nombre doit être compris entre 1 et 26.");
        }
    }

    private boolean configurerManuellement(Groupe groupe) {
        while (true) {
            sortie.println("\n--- Configuration ---");
            sortie.println("1) ajouter une relation");
            sortie.println("2) définir les préférences");
            sortie.println("3) fin");
            Integer choix = lireEntier();
            if (choix == null) {
                return false;
            }
            if (choix == 1) {
                saisirRelation(groupe);
            } else if (choix == 2) {
                saisirPreferences(groupe);
            } else if (choix == 3) {
                List<Personne> manquants = groupe.verifierPreferences();
                if (manquants.isEmpty()) {
                    return true;
                }
                afficherErreur("Préférences absentes ou incomplètes pour : " + formaterNoms(manquants) + ".");
            } else {
                afficherErreur("Réponse incorrecte : tapez un nombre entre 1 et 3.");
            }
        }
    }

    private int boucleMenuPrincipal(Session session) {
        while (true) {
            sortie.println("\n--- Menu ---");
            sortie.println("1) afficher l'affectation actuelle");
            sortie.println("2) résolution automatique");
            sortie.println("3) sauvegarder la solution actuelle");
            sortie.println("4) fin");

            Integer choix = lireEntier();
            if (choix == null) {
                return 0;
            }
            switch (choix) {
                case 1 -> afficherEtatFichier(session);
                case 2 -> {
                    int avant = session.getCout();
                    session.resoudre();
                    int apres = session.getCout();
                    sortie.println("Meilleure solution trouvée. Coût : " + apres
                            + " (avant la recherche : " + avant + ").");
                    afficherAffectationLignes(session);
                }
                case 3 -> saisirSauvegarde(session);
                case 4 -> {
                    sortie.println("Au revoir.");
                    return 0;
                }
                default -> afficherErreur("Réponse incorrecte : tapez un nombre entre 1 et 4.");
            }
        }
    }

    private int boucleMenuManuel(Session session) {
        while (true) {
            sortie.println("\n--- Menu ---");
            sortie.println("1) échanger deux personnes");
            sortie.println("2) afficher le nombre de jaloux");
            sortie.println("3) fin");

            Integer choix = lireEntier();
            if (choix == null) {
                return 0;
            }
            switch (choix) {
                case 1 -> saisirEchange(session);
                case 2 -> {
                    sortie.println("Nombre de personnes jalouses : " + session.getCout());
                    afficherAffectationLignes(session);
                }
                case 3 -> {
                    sortie.println("Au revoir.");
                    return 0;
                }
                default -> afficherErreur("Réponse incorrecte : tapez un nombre entre 1 et 3.");
            }
        }
    }

    private void saisirRelation(Groupe groupe) {
        String a = demanderLigne("Première personne : ").toUpperCase();
        String b = demanderLigne("Seconde personne : ").toUpperCase();
        if (a.equals(b)) {
            afficherErreur("Il faut deux personnes différentes.");
            return;
        }
        try {
            groupe.ajouterRelation(a, b);
            sortie.println("Relation ajoutée entre " + a + " et " + b + ".");
        } catch (IllegalArgumentException e) {
            afficherErreur(e.getMessage());
        }
    }

    private void saisirPreferences(Groupe groupe) {
        String ligne = demanderLigne(
                "Personne puis chambres, de la préférée à la moins aimée (ex. : A 1 3 2) : ");
        if (ligne.isEmpty()) {
            afficherErreur("Il faut donner un nom de personne puis la liste des chambres.");
            return;
        }
        String[] parties = ligne.split("\\s+");
        if (parties.length < 2) {
            afficherErreur("Il faut donner un nom de personne puis la liste des chambres.");
            return;
        }
        String nom = parties[0].toUpperCase();
        List<String> prefs = new ArrayList<>();
        for (int i = 1; i < parties.length; i++) {
            prefs.add(parties[i]);
        }
        try {
            groupe.definirPreferences(nom, prefs);
            sortie.println("Préférences enregistrées pour " + nom + ".");
        } catch (IllegalArgumentException e) {
            afficherErreur(e.getMessage());
        }
    }

    private void saisirEchange(Session session) {
        String a = demanderLigne("Première personne : ").toUpperCase();
        String b = demanderLigne("Seconde personne : ").toUpperCase();
        try {
            session.echanger(a, b);
            afficherAffectationLignes(session);
        } catch (IllegalArgumentException | IllegalStateException e) {
            afficherErreur(e.getMessage());
        }
    }

    private String resoudreCheminSauvegarde(String saisie) {
        Path p = Path.of(saisie);
        if (p.getParent() == null) {
            return Path.of(DOSSIER_SAUVEGARDE_DEFAUT, saisie).toString();
        }
        return saisie;
    }

    private void saisirSauvegarde(Session session) {
        String saisie = demanderLigne("Nom du fichier de sauvegarde : ");
        if (saisie.isBlank()) {
            afficherErreur("Le nom du fichier ne peut pas être vide.");
            return;
        }
        String chemin = resoudreCheminSauvegarde(saisie);

        if (cheminFichierCourant != null) {
            Path origine = Path.of(cheminFichierCourant).toAbsolutePath().normalize();
            Path cible = Path.of(chemin).toAbsolutePath().normalize();
            if (origine.equals(cible)) {
                afficherErreur("Le fichier de sauvegarde doit être différent du fichier du groupe.");
                return;
            }
        }

        Path cible = Path.of(chemin);
        if (Files.exists(cible) && !confirmerRemplacement()) {
            sortie.println("Sauvegarde annulée.");
            return;
        }

        try {
            session.sauvegarder(chemin);
            sortie.println("Solution enregistrée dans « " + chemin + " ».");
        } catch (FileNotFoundException e) {
            afficherErreur("Impossible de créer le fichier « " + chemin + " ».");
        } catch (IOException | IllegalArgumentException | IllegalStateException e) {
            afficherErreur(e.getMessage());
        }
    }

    private boolean confirmerRemplacement() {
        while (true) {
            sortie.print("Ce fichier existe déjà. Le remplacer ? (o/n) : ");
            if (!scanner.hasNextLine()) {
                sortie.println();
                return false; // saisie terminée : on ne remplace rien
            }
            String rep = lireLigneTrim().toLowerCase();
            if (rep.equals("o") || rep.equals("oui")) {
                return true;
            }
            if (rep.equals("n") || rep.equals("non")) {
                return false;
            }
            afficherErreur("Répondez par « o » (oui) ou « n » (non).");
        }
    }

    private void afficherEtatFichier(Session session) {
        afficherAffectationLignes(session);
        List<Personne> jaloux = session.getJaloux();
        if (jaloux.isEmpty()) {
            sortie.println("Coût : 0 personne(s) jalouse(s).");
        } else {
            sortie.println("Coût : " + session.getCout() + " personne(s) jalouse(s) : "
                    + formaterNoms(jaloux) + ".");
        }
    }

    private void afficherAffectationLignes(Session session) {
        String texte = session.getAffectation().toString();
        for (String element : texte.split("\\R+")) {
            if (!element.isBlank()) {
                sortie.println(element);
            }
        }
    }

    private Integer lireEntier() {
        while (true) {
            try {
                int valeur = scanner.nextInt();
                scanner.nextLine();
                return valeur;
            } catch (InputMismatchException e) {
                try {
                    scanner.nextLine();
                } catch (NoSuchElementException ignored) {
                    sortie.println("Fin de la saisie.");
                    return null;
                }
                afficherErreur("Ce n'est pas un nombre entier.");
            } catch (NoSuchElementException e) {
                sortie.println("Fin de la saisie.");
                return null;
            }
        }
    }

    /** Affiche une question puis lit la réponse, sans espaces autour. */
    private String demanderLigne(String question) {
        sortie.print(question);
        return lireLigneTrim();
    }

    private String lireLigneTrim() {
        try {
            return scanner.nextLine().trim();
        } catch (NoSuchElementException e) {
            return "";
        }
    }

    private String formaterNoms(List<Personne> personnes) {
        List<String> noms = new ArrayList<>();
        for (Personne p : personnes) {
            noms.add(p.getNom());
        }
        return String.join(", ", noms);
    }

    private void afficherErreur(String message) {
        sortie.println("Erreur : " + message);
    }
}