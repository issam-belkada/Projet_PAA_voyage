package voyage.appli;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import voyage.algo.Solveur;
import voyage.algo.SolveurAmeliore;
import voyage.io.FormatFichierException;
import voyage.io.LecteurGroupe;
import voyage.io.SauvegardeSolution;
import voyage.modele.Affectation;
import voyage.modele.Groupe;
import voyage.modele.Personne;

/**
 * Situation courante du programme : un groupe, l'affectation actuelle, et les actions possibles
 * (échanger, résoudre automatiquement, sauvegarder).
 * <p>
 * Cette classe regroupe les règles du programme, indépendantes de l'interface : la console et
 * l'interface graphique n'ont qu'à l'appeler et à afficher les résultats ou les erreurs. Elle ne
 * fait aucune entrée-sortie à l'écran.
 */
public class Session {

	/** Le groupe décrit (ne change plus une fois la session créée). */
	private final Groupe groupe;

	/** L'algorithme utilisé par la résolution automatique. */
	private final Solveur solveur;

	/** Chemin du fichier qui décrit le groupe, ou null si le groupe a été saisi à la main. */
	private final String cheminGroupe;

	/** L'affectation actuelle. */
	private Affectation affectationCourante;

	/**
	 * Crée une session. L'affectation de départ est l'affectation naïve.
	 *
	 * @param groupe le groupe, prêt à être résolu
	 * @param solveur l'algorithme de résolution automatique
	 * @param cheminGroupe le chemin du fichier qui décrit le groupe, ou null si le groupe a été saisi à la main
	 * @throws IllegalArgumentException si le groupe ou le solveur est absent
	 * @throws IllegalStateException si le groupe n'est pas prêt (voir {@link Groupe#affectationNaive()})
	 */
	public Session(Groupe groupe, Solveur solveur, String cheminGroupe) {
		if (groupe == null || solveur == null)
			throw new IllegalArgumentException("Le groupe et le solveur sont obligatoires.");
		this.groupe = groupe;
		this.solveur = solveur;
		this.cheminGroupe = cheminGroupe;
		this.affectationCourante = groupe.affectationNaive();
	}

	/**
	 * Crée une session à partir d'un fichier de description de groupe, avec les réglages par défaut
	 * de l'algorithme de résolution.
	 *
	 * @param chemin le chemin, relatif ou absolu, du fichier
	 * @return la session
	 * @throws java.io.FileNotFoundException si le fichier n'existe pas ou ne peut pas être ouvert
	 * @throws IOException si une erreur survient pendant la lecture
	 * @throws FormatFichierException si le contenu du fichier ne respecte pas le format
	 */
	public static Session depuisFichier(String chemin) throws IOException, FormatFichierException {
		Groupe groupe = new LecteurGroupe().lire(chemin);
		return new Session(groupe, SolveurAmeliore.parDefaut(groupe.getNbPersonnes()), chemin);
	}

	/**
	 * @return le groupe
	 */
	public Groupe getGroupe() {
		return groupe;
	}

	/**
	 * @return une copie de l'affectation actuelle (la modifier ne change pas la session)
	 */
	public Affectation getAffectation() {
		return affectationCourante.copier();
	}

	/**
	 * @return le coût de l'affectation actuelle : le nombre de personnes jalouses
	 */
	public int getCout() {
		return groupe.cout(affectationCourante);
	}

	/**
	 * @return les personnes jalouses dans l'affectation actuelle
	 */
	public List<Personne> getJaloux() {
		return groupe.personnesJalouses(affectationCourante);
	}

	/**
	 * Échange les chambres de deux personnes dans l'affectation actuelle.
	 *
	 * @param nomA nom de la première personne
	 * @param nomB nom de la seconde personne
	 * @throws IllegalArgumentException si une personne n'existe pas ou si les deux noms sont identiques
	 */
	public void echanger(String nomA, String nomB) {
		Personne a = groupe.getPersonne(nomA);
		Personne b = groupe.getPersonne(nomB);
		if (a == null)
			throw new IllegalArgumentException("La personne " + nomA + " n'existe pas.");
		if (b == null)
			throw new IllegalArgumentException("La personne " + nomB + " n'existe pas.");
		if (a.equals(b))
			throw new IllegalArgumentException("Il faut deux personnes différentes.");
		affectationCourante.echanger(a, b);
	}

	/**
	 * Lance la résolution automatique. La solution trouvée remplace l'affectation actuelle seulement
	 * si elle est strictement meilleure : on ne perd jamais une bonne solution.
	 *
	 * @return le coût de l'affectation actuelle après la résolution
	 */
	public int resoudre() {
		Affectation proposee = solveur.resoudre(groupe);
		if (groupe.cout(proposee) < getCout())
			affectationCourante = proposee;
		return getCout();
	}

	/**
	 * Vérifie qu'un nom de fichier peut servir à sauvegarder la solution : il n'est pas vide, il est
	 * valide et il est différent du fichier qui décrit le groupe.
	 *
	 * @param chemin le chemin du fichier de sauvegarde
	 * @throws IllegalArgumentException si le nom est vide, invalide ou désigne le fichier du groupe
	 */
	public void verifierCheminSauvegarde(String chemin) {
		if (chemin == null || chemin.isBlank())
			throw new IllegalArgumentException("Le nom du fichier ne peut pas être vide.");
		try {
			Path cible = Paths.get(chemin.trim()).toAbsolutePath().normalize();
			if (cheminGroupe != null) {
				Path source = Paths.get(cheminGroupe).toAbsolutePath().normalize();
				if (cible.equals(source) || memeFichier(cible, source))
					throw new IllegalArgumentException(
							"Le fichier de sauvegarde doit être différent du fichier du groupe (" + cheminGroupe + ").");
			}
		} catch (InvalidPathException e) {
			throw new IllegalArgumentException("Le nom de fichier « " + chemin + " » n'est pas valide.");
		}
	}

	/**
	 * Enregistre l'affectation actuelle dans un fichier. Un fichier existant est remplacé.
	 *
	 * @param chemin le chemin du fichier de sauvegarde
	 * @throws IllegalArgumentException si le nom est vide, invalide ou désigne le fichier du groupe
	 * @throws java.io.FileNotFoundException si le fichier ne peut pas être créé (dossier absent, droits...)
	 * @throws IOException si une erreur survient pendant l'écriture
	 */
	public void sauvegarder(String chemin) throws IOException {
		verifierCheminSauvegarde(chemin);
		new SauvegardeSolution().sauvegarder(groupe, affectationCourante, chemin.trim());
	}

	/**
	 * @return vrai si les deux chemins désignent le même fichier existant (liens, majuscules...)
	 */
	private boolean memeFichier(Path a, Path b) {
		try {
			return Files.exists(a) && Files.exists(b) && Files.isSameFile(a, b);
		} catch (IOException e) {
			return false;
		}
	}
}