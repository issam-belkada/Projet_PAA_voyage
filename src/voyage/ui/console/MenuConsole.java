package voyage.ui.console;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.InputMismatchException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

import voyage.algo.SolveurAmeliore;
import voyage.appli.Session;
import voyage.io.FormatFichierException;
import voyage.modele.Groupe;
import voyage.modele.Personne;

/**
 * Interface textuelle du programme : menus, saisies, affichage et messages d'erreur.
 * <p>
 * Deux modes, selon les arguments de la ligne de commande :
 * <ul>
 * <li><strong>avec un argument</strong> (le chemin d'un fichier) : le groupe est lu dans le fichier, puis un
 * menu à quatre options permet d'afficher l'affectation, de lancer la résolution automatique, de
 * sauvegarder la solution ou de quitter ;</li>
 * <li><strong>sans argument</strong> : le groupe est construit à la main (personnes A, B, C... et chambres
 * 1, 2, 3...), puis l'utilisateur cherche une meilleure affectation en échangeant des chambres.</li>
 * </ul>
 * Cette classe est la seule à lire le clavier et à écrire à l'écran. Elle gère les erreurs de saisie
 * (choix hors du menu, texte à la place d'un nombre) et les erreurs de fichier.
 */
public class MenuConsole {

	/** Nombre maximal de personnes en mode manuel (une lettre de l'alphabet chacune). */
	private static final int NB_MAX_MANUEL = 26;

	/** Source des saisies. */
	private final Scanner entree;

	/** Destination des affichages. */
	private final PrintStream sortie;

	/**
	 * Crée l'interface.
	 *
	 * @param entree la source des saisies de l'utilisateur
	 * @param sortie la destination des messages
	 */
	public MenuConsole(Scanner entree, PrintStream sortie) {
		this.entree = entree;
		this.sortie = sortie;
	}

	/**
	 * Lance le programme.
	 *
	 * @param args aucun argument pour le mode manuel, ou le chemin du fichier décrivant le groupe
	 * @return 0 si le programme s'est terminé normalement, 1 si une erreur l'a arrêté
	 */
	public int demarrer(String[] args) {
		try {
			if (args.length == 0)
				return demarrerManuel();
			if (args.length > 1) {
				afficherErreur("Un seul argument est attendu : le chemin du fichier décrivant le groupe.");
				return 1;
			}
			return demarrerAvecFichier(args[0]);
		} catch (NoSuchElementException e) {
			// la saisie s'est arrêtée (fin du flux d'entrée) : on termine proprement
			sortie.println();
			sortie.println("Fin de la saisie : le programme s'arrête.");
			return 0;
		}
	}

	// ------------------------------------------------------------- mode fichier

	/**
	 * Mode fichier : lit le groupe, puis affiche le menu à quatre options.
	 */
	private int demarrerAvecFichier(String chemin) {
		Session session;
		try {
			session = Session.depuisFichier(chemin);
		} catch (FileNotFoundException e) {
			afficherErreur("Le fichier « " + chemin + " » est introuvable ou ne peut pas être ouvert.");
			return 1;
		} catch (FormatFichierException e) {
			afficherErreur("Le fichier « " + chemin + " » n'est pas valide.");
			sortie.println(e.getMessage());
			return 1;
		} catch (IOException e) {
			afficherErreur("Impossible de lire le fichier « " + chemin + " » : " + e.getMessage());
			return 1;
		}
		Groupe groupe = session.getGroupe();
		sortie.println("Groupe chargé : " + groupe.getNbPersonnes() + " personne(s) et "
				+ groupe.getNbChambres() + " chambre(s).");
		menuPrincipal(session);
		return 0;
	}

	/**
	 * Menu à quatre options : afficher, résoudre, sauvegarder, fin.
	 */
	private void menuPrincipal(Session session) {
		int choix;
		do {
			sortie.println();
			sortie.println("1) afficher l'affectation actuelle");
			sortie.println("2) résolution automatique");
			sortie.println("3) sauvegarder la solution actuelle");
			sortie.println("4) fin");
			choix = lireChoix(4);
			switch (choix) {
			case 1:
				afficherAffectationEtCout(session);
				break;
			case 2:
				resoudre(session);
				break;
			case 3:
				sauvegarder(session);
				break;
			default:
				sortie.println("Au revoir.");
			}
		} while (choix != 4);
	}

	/** Option 1 : affiche l'affectation actuelle, son coût et les personnes jalouses. */
	private void afficherAffectationEtCout(Session session) {
		sortie.println("Affectation actuelle :");
		sortie.print(session.getAffectation());
		int cout = session.getCout();
		if (cout == 0) {
			sortie.println("Coût : 0 (personne n'est jaloux).");
		} else {
			sortie.println("Coût : " + cout + " personne(s) jalouse(s) : " + noms(session.getJaloux()) + ".");
		}
	}

	/** Option 2 : lance la résolution automatique et affiche le coût obtenu. */
	private void resoudre(Session session) {
		int avant = session.getCout();
		sortie.println("Recherche d'une meilleure solution en cours...");
		int apres = session.resoudre();
		sortie.println("Meilleure solution trouvée. Coût : " + apres + " (avant la recherche : " + avant + ").");
	}

	/** Option 3 : demande un nom de fichier et y enregistre la solution actuelle. */
	private void sauvegarder(Session session) {
		sortie.print("Nom du fichier de sauvegarde : ");
		String nom = entree.nextLine().trim();
		try {
			session.verifierCheminSauvegarde(nom);
		} catch (IllegalArgumentException e) {
			afficherErreur(e.getMessage());
			return;
		}
		if (new File(nom).exists() && !confirmer("Le fichier « " + nom + " » existe déjà. Le remplacer ? (o/n) : ")) {
			sortie.println("Sauvegarde annulée.");
			return;
		}
		try {
			session.sauvegarder(nom);
			sortie.println("Solution enregistrée dans « " + nom + " ».");
		} catch (FileNotFoundException e) {
			afficherErreur("Impossible de créer le fichier « " + nom + " » (dossier introuvable ou accès refusé).");
		} catch (IOException e) {
			afficherErreur("Erreur pendant l'écriture du fichier « " + nom + " » : " + e.getMessage());
		}
	}

	// ------------------------------------------------------------- mode manuel

	/**
	 * Mode manuel (partie 1) : construction du groupe à la main, puis échanges de chambres.
	 */
	private int demarrerManuel() {
		int n = lireEntierDans("Nombre de personnes (1 à " + NB_MAX_MANUEL + ") : ", 1, NB_MAX_MANUEL);
		Groupe groupe = new Groupe();
		for (int i = 0; i < n; i++) {
			groupe.ajouterPersonne(String.valueOf((char) ('A' + i)));
			groupe.ajouterChambre(String.valueOf(i + 1));
		}
		menuConfiguration(groupe);

		Session session = new Session(groupe, SolveurAmeliore.parDefaut(n), null);
		sortie.println("Affectation initiale :");
		sortie.print(session.getAffectation());
		menuEchange(session);
		return 0;
	}

	/**
	 * Menu de configuration : relations, préférences, fin. La sortie est refusée tant que des
	 * préférences sont absentes ou incomplètes.
	 */
	private void menuConfiguration(Groupe groupe) {
		boolean termine = false;
		while (!termine) {
			sortie.println();
			sortie.println("1) ajouter une relation entre deux personnes");
			sortie.println("2) ajouter les préférences d'une personne");
			sortie.println("3) fin");
			switch (lireChoix(3)) {
			case 1:
				saisirRelation(groupe);
				break;
			case 2:
				saisirPreferences(groupe);
				break;
			default:
				List<Personne> fautifs = groupe.verifierPreferences();
				if (fautifs.isEmpty())
					termine = true;
				else
					afficherErreur("Préférences absentes ou incomplètes pour : " + noms(fautifs) + ".");
			}
		}
	}

	/**
	 * Menu d'amélioration manuelle : échange, nombre de jaloux, fin. L'affectation est réaffichée
	 * après chaque action.
	 */
	private void menuEchange(Session session) {
		boolean termine = false;
		while (!termine) {
			sortie.println();
			sortie.println("1) échanger les chambres de deux personnes");
			sortie.println("2) afficher le nombre de personnes jalouses");
			sortie.println("3) fin");
			switch (lireChoix(3)) {
			case 1:
				saisirEchange(session);
				sortie.print(session.getAffectation());
				break;
			case 2:
				sortie.println("Nombre de personnes jalouses : " + session.getCout());
				sortie.print(session.getAffectation());
				break;
			default:
				termine = true;
			}
		}
	}

	/** Demande deux noms et ajoute la relation « ne s'aiment pas ». */
	private void saisirRelation(Groupe groupe) {
		sortie.print("Première personne : ");
		String a = entree.nextLine().trim().toUpperCase();
		sortie.print("Seconde personne : ");
		String b = entree.nextLine().trim().toUpperCase();
		try {
			groupe.ajouterRelation(a, b);
			sortie.println("Relation ajoutée entre " + a + " et " + b + ".");
		} catch (IllegalArgumentException e) {
			afficherErreur(e.getMessage());
		}
	}

	/** Lit une ligne du type « A 1 2 3 » et enregistre les préférences. */
	private void saisirPreferences(Groupe groupe) {
		sortie.print("Préférences (exemple : A 1 2 3) : ");
		String ligne = entree.nextLine().trim();
		if (ligne.isEmpty()) {
			afficherErreur("Il faut donner un nom de personne puis la liste des chambres.");
			return;
		}
		List<String> mots = new ArrayList<>(Arrays.asList(ligne.split("\\s+")));
		String nom = mots.remove(0).toUpperCase();
		try {
			groupe.definirPreferences(nom, mots);
			sortie.println("Préférences enregistrées pour " + nom + ".");
		} catch (IllegalArgumentException e) {
			afficherErreur(e.getMessage());
		}
	}

	/** Demande deux noms et échange leurs chambres. */
	private void saisirEchange(Session session) {
		sortie.print("Première personne : ");
		String a = entree.nextLine().trim().toUpperCase();
		sortie.print("Seconde personne : ");
		String b = entree.nextLine().trim().toUpperCase();
		try {
			session.echanger(a, b);
		} catch (IllegalArgumentException e) {
			afficherErreur(e.getMessage());
		}
	}

	// ------------------------------------------------------------------ outils

	/**
	 * Lit un choix de menu entre 1 et le maximum, en redemandant tant que la réponse est incorrecte.
	 */
	private int lireChoix(int max) {
		while (true) {
			int choix = lireEntier("Votre choix : ");
			if (choix >= 1 && choix <= max)
				return choix;
			afficherErreur("Réponse incorrecte : tapez un nombre entre 1 et " + max + ".");
		}
	}

	/**
	 * Lit un nombre entier compris entre min et max, en redemandant tant que la réponse est incorrecte.
	 */
	private int lireEntierDans(String invite, int min, int max) {
		while (true) {
			int valeur = lireEntier(invite);
			if (valeur >= min && valeur <= max)
				return valeur;
			afficherErreur("Le nombre doit être compris entre " + min + " et " + max + ".");
		}
	}

	/**
	 * Lit un nombre entier. Si la saisie n'est pas un entier (texte, nombre à virgule...),
	 * l'erreur est signalée et la question est reposée.
	 */
	private int lireEntier(String invite) {
		while (true) {
			sortie.print(invite);
			try {
				int valeur = entree.nextInt();
				entree.nextLine(); // fin de la ligne
				return valeur;
			} catch (InputMismatchException e) {
				entree.nextLine(); // on jette la saisie incorrecte
				afficherErreur("Ce n'est pas un nombre entier. Veuillez recommencer.");
			}
		}
	}

	/**
	 * Pose une question à laquelle on répond par « o » (oui) ou « n » (non).
	 */
	private boolean confirmer(String question) {
		while (true) {
			sortie.print(question);
			String reponse = entree.nextLine().trim().toLowerCase();
			if (reponse.equals("o") || reponse.equals("oui"))
				return true;
			if (reponse.equals("n") || reponse.equals("non"))
				return false;
			afficherErreur("Répondez par « o » (oui) ou « n » (non).");
		}
	}

	/** @return les noms séparés par des virgules */
	private String noms(List<Personne> personnes) {
		List<String> noms = new ArrayList<>();
		for (Personne p : personnes)
			noms.add(p.getNom());
		return String.join(", ", noms);
	}

	/** Affiche un message d'erreur. */
	private void afficherErreur(String message) {
		sortie.println("Erreur : " + message);
	}
}