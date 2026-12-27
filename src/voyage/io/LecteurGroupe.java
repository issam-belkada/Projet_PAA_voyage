package voyage.io;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import voyage.modele.Groupe;
import voyage.modele.Personne;

/**
 * Lit la description d'un groupe dans un fichier texte et construit le {@link Groupe}
 * correspondant, en vérifiant que le fichier respecte le format.
 * <p>
 * Format attendu, une définition par ligne, chacune terminée par un point :
 * <pre>
 * personne(nom).
 * chambre(nom).
 * deteste(nom_personne_1,nom_personne_2).
 * preferences(nom_personne,chambre_preferee,...,chambre_la_moins_aimee).
 * </pre>
 * Les définitions doivent venir dans cet ordre : d'abord toutes les personnes, puis toutes les
 * chambres, puis les relations « deteste », puis les préférences (une ligne par personne).
 * Les noms ne contiennent que des lettres, des chiffres et le caractère « _ ».
 * Les lignes vides et les espaces autour des éléments sont ignorés.
 * <p>
 * La lecture s'arrête à la première erreur, signalée par une {@link FormatFichierException}
 * qui indique la ligne concernée. Cette classe ne fait aucune sortie à l'écran.
 * Un même lecteur peut servir plusieurs fois, mais pas en parallèle.
 */
public class LecteurGroupe {

	/** Les quatre types de lignes, dans l'ordre où ils doivent apparaître. */
	private enum Phase {
		/** Lignes « personne ». */
		PERSONNES("personne"),
		/** Lignes « chambre ». */
		CHAMBRES("chambre"),
		/** Lignes « deteste ». */
		RELATIONS("deteste"),
		/** Lignes « preferences ». */
		PREFERENCES("preferences");

		/** Mot-clé qui commence les lignes de cette phase. */
		private final String motCle;

		/**
		 * Associe une phase à son mot-clé.
		 *
		 * @param motCle le mot-clé qui commence les lignes
		 */
		Phase(String motCle) {
			this.motCle = motCle;
		}

		/**
		 * @param mot le mot-clé lu dans le fichier
		 * @return la phase correspondante, ou null si le mot est inconnu
		 */
		static Phase pourMotCle(String mot) {
			for (Phase p : values()) {
				if (p.motCle.equals(mot))
					return p;
			}
			return null;
		}
	}

	/** Phrase rappelant l'ordre des définitions, ajoutée aux messages d'erreur d'ordre. */
	private static final String ORDRE_ATTENDU = "Ordre attendu : personne, chambre, deteste, preferences.";

	/** Numéro de la ligne en cours de lecture (à partir de 1). */
	private int numeroLigne;

	/** Dernier type de ligne rencontré, ou null au début du fichier. */
	private Phase phaseCourante;

	/** Groupe en cours de construction. */
	private Groupe groupe;

	/** Vrai quand on a vérifié qu'il y a autant de personnes que de chambres. */
	private boolean equilibreVerifie;

	/**
	 * Lit un fichier de description de groupe (encodé en UTF-8).
	 *
	 * @param chemin le chemin, relatif ou absolu, du fichier
	 * @return le groupe décrit par le fichier
	 * @throws java.io.FileNotFoundException si le fichier n'existe pas ou ne peut pas être ouvert
	 * @throws IOException si une erreur survient pendant la lecture
	 * @throws FormatFichierException si le contenu ne respecte pas le format
	 */
	public Groupe lire(String chemin) throws IOException, FormatFichierException {
		try (Reader source = new FileReader(chemin, StandardCharsets.UTF_8)) {
			return lire(source);
		}
	}

	/**
	 * Lit une description de groupe depuis une source de texte. La source n'est pas fermée.
	 *
	 * @param source le texte à lire
	 * @return le groupe décrit
	 * @throws IOException si une erreur survient pendant la lecture
	 * @throws FormatFichierException si le contenu ne respecte pas le format
	 */
	public Groupe lire(Reader source) throws IOException, FormatFichierException {
		numeroLigne = 0;
		phaseCourante = null;
		groupe = new Groupe();
		equilibreVerifie = false;

		BufferedReader lecteur = new BufferedReader(source);
		String ligne;
		while ((ligne = lecteur.readLine()) != null) {
			numeroLigne++;
			if (numeroLigne == 1 && ligne.startsWith("\uFEFF"))
				ligne = ligne.substring(1); // marque d'ordre des octets ajoutée par certains éditeurs
			analyserLigne(ligne.trim());
		}
		verifierFinDeFichier();
		return groupe;
	}

	/**
	 * Analyse une ligne : vérifie sa forme, son ordre et son nombre d'arguments, puis l'applique au groupe.
	 *
	 * @param ligne la ligne sans espaces de début et de fin
	 * @throws FormatFichierException si la ligne est incorrecte
	 */
	private void analyserLigne(String ligne) throws FormatFichierException {
		if (ligne.isEmpty())
			return;
		if (!ligne.endsWith("."))
			throw erreur("il manque le point à la fin de la ligne.");

		String corps = ligne.substring(0, ligne.length() - 1).trim();
		int ouvrante = corps.indexOf('(');
		if (ouvrante <= 0 || !corps.endsWith(")"))
			throw erreur("la ligne n'a pas la forme attendue : mot(arguments).");
		String interieur = corps.substring(ouvrante + 1, corps.length() - 1);
		if (interieur.contains("(") || interieur.contains(")"))
			throw erreur("la ligne n'a pas la forme attendue : mot(arguments). "
					+ "Une seule définition par ligne, avec une seule paire de parenthèses.");

		String motCle = corps.substring(0, ouvrante).trim();
		Phase phase = Phase.pourMotCle(motCle);
		if (phase == null)
			throw erreur("le mot « " + motCle + " » est inconnu. Mots autorisés : personne, chambre, deteste, preferences.");

		verifierOrdre(phase);
		List<String> arguments = decouperArguments(interieur);
		verifierNombreArguments(phase, arguments);
		for (String nom : arguments)
			verifierNom(nom);
		appliquer(phase, arguments);
	}

	/**
	 * Vérifie que le type de ligne n'arrive pas trop tôt, puis, au passage aux relations,
	 * qu'il y a autant de personnes que de chambres.
	 *
	 * @param phase le type de la ligne lue
	 * @throws FormatFichierException si l'ordre n'est pas respecté ou si les nombres diffèrent
	 */
	private void verifierOrdre(Phase phase) throws FormatFichierException {
		if (phaseCourante != null && phase.compareTo(phaseCourante) < 0)
			throw erreur("une ligne « " + phase.motCle + " » ne peut pas venir après une ligne « "
					+ phaseCourante.motCle + " ». " + ORDRE_ATTENDU);
		if (phase.compareTo(Phase.RELATIONS) >= 0 && !equilibreVerifie)
			verifierEquilibre();
		phaseCourante = phase;
	}

	/**
	 * Vérifie qu'il y a au moins une personne et autant de personnes que de chambres.
	 *
	 * @throws FormatFichierException sinon
	 */
	private void verifierEquilibre() throws FormatFichierException {
		if (groupe.getNbPersonnes() == 0)
			throw erreur("aucune personne n'est définie : il faut au moins une personne.");
		if (groupe.getNbPersonnes() != groupe.getNbChambres())
			throw erreur("il y a " + groupe.getNbPersonnes() + " personne(s) mais " + groupe.getNbChambres()
					+ " chambre(s) : il faut autant de personnes que de chambres.");
		equilibreVerifie = true;
	}

	/**
	 * Découpe l'intérieur des parenthèses en noms séparés par des virgules.
	 *
	 * @param interieur le texte entre parenthèses
	 * @return la liste des arguments, sans espaces autour
	 * @throws FormatFichierException si un argument est vide
	 */
	private List<String> decouperArguments(String interieur) throws FormatFichierException {
		List<String> arguments = new ArrayList<>();
		for (String morceau : interieur.split(",", -1)) {
			String nom = morceau.trim();
			if (nom.isEmpty())
				throw erreur("un argument est vide (virgule en trop ou nom oublié).");
			arguments.add(nom);
		}
		return arguments;
	}

	/**
	 * Vérifie le nombre d'arguments : 1 pour personne et chambre, 2 pour deteste,
	 * et la personne suivie de toutes les chambres pour preferences.
	 *
	 * @param phase le type de la ligne
	 * @param arguments les arguments lus
	 * @throws FormatFichierException si le nombre est incorrect
	 */
	private void verifierNombreArguments(Phase phase, List<String> arguments) throws FormatFichierException {
		int donnes = arguments.size();
		switch (phase) {
		case PERSONNES:
		case CHAMBRES:
			if (donnes != 1)
				throw erreur("« " + phase.motCle + " » attend exactement 1 argument, mais " + donnes
						+ " ont été donnés.");
			break;
		case RELATIONS:
			if (donnes != 2)
				throw erreur("« deteste » attend exactement 2 personnes, mais " + donnes + " ont été données.");
			break;
		default:
			int chambres = groupe.getNbChambres();
			if (donnes != chambres + 1)
				throw erreur("« preferences » attend une personne suivie de " + chambres + " chambres (soit "
						+ (chambres + 1) + " noms), mais " + donnes + " nom(s) ont été donnés.");
		}
	}

	/**
	 * Vérifie qu'un nom ne contient que des lettres, des chiffres ou le caractère « _ ».
	 *
	 * @param nom le nom à contrôler
	 * @throws FormatFichierException si un caractère interdit est présent
	 */
	private void verifierNom(String nom) throws FormatFichierException {
		for (int i = 0; i < nom.length(); i++) {
			char c = nom.charAt(i);
			if (!Character.isLetterOrDigit(c) && c != '_')
				throw erreur("le nom « " + nom + " » n'est pas valide : seuls les lettres, les chiffres "
						+ "et le caractère _ sont autorisés.");
		}
	}

	/**
	 * Applique la ligne au groupe. Les erreurs du modèle (doublon, nom inconnu...) sont
	 * transformées en erreur de format avec le numéro de ligne.
	 *
	 * @param phase le type de la ligne
	 * @param arguments les arguments, déjà vérifiés
	 * @throws FormatFichierException si le groupe refuse la définition
	 */
	private void appliquer(Phase phase, List<String> arguments) throws FormatFichierException {
		try {
			switch (phase) {
			case PERSONNES:
				groupe.ajouterPersonne(arguments.get(0));
				break;
			case CHAMBRES:
				groupe.ajouterChambre(arguments.get(0));
				break;
			case RELATIONS:
				groupe.ajouterRelation(arguments.get(0), arguments.get(1));
				break;
			default:
				String nom = arguments.get(0);
				Personne p = groupe.getPersonne(nom);
				if (p != null && !p.getPreferencesOrdonnees().isEmpty())
					throw erreur("les préférences de " + nom + " sont déjà définies.");
				groupe.definirPreferences(nom, arguments.subList(1, arguments.size()));
			}
		} catch (IllegalArgumentException e) {
			throw erreur(e.getMessage());
		}
	}

	/**
	 * Contrôles à la fin du fichier : au moins une personne, autant de personnes que de chambres
	 * et des préférences pour chaque personne. Ces erreurs ne concernent aucune ligne précise.
	 *
	 * @throws FormatFichierException si une information manque
	 */
	private void verifierFinDeFichier() throws FormatFichierException {
		numeroLigne = 0;
		if (!equilibreVerifie)
			verifierEquilibre();
		List<Personne> fautifs = groupe.verifierPreferences();
		if (!fautifs.isEmpty()) {
			StringBuilder noms = new StringBuilder();
			for (Personne p : fautifs) {
				if (noms.length() > 0)
					noms.append(", ");
				noms.append(p.getNom());
			}
			throw erreur("il manque les préférences de : " + noms + ".");
		}
	}

	/**
	 * @param detail l'explication de l'erreur
	 * @return une erreur de format pour la ligne en cours
	 */
	private FormatFichierException erreur(String detail) {
		return new FormatFichierException(numeroLigne, detail);
	}
}