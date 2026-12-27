package voyage.io;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import voyage.modele.Affectation;
import voyage.modele.Chambre;
import voyage.modele.Groupe;
import voyage.modele.Personne;

/**
 * Enregistre une solution dans un fichier texte (encodé en UTF-8).
 * <p>
 * Le fichier commence par la description du groupe, dans le même format que celui lu par
 * {@link LecteurGroupe} (lignes personne, chambre, deteste, preferences), puis donne la solution :
 * <pre>
 * affectation(nom_personne,nom_chambre).   (une ligne par personne)
 * cout(nombre_de_personnes_jalouses).
 * </pre>
 * Chaque relation « deteste » n'est écrite qu'une seule fois. Le fichier produit est un résultat :
 * il n'est pas destiné à être relu par {@link LecteurGroupe}, qui ne connaît pas les mots
 * « affectation » et « cout ».
 * <p>
 * Cette classe ne fait aucune sortie à l'écran.
 */
public class SauvegardeSolution {

	/** Séparateur de lignes utilisé dans le fichier. */
	private static final String FIN_DE_LIGNE = "\n";

	/**
	 * Écrit la solution dans un fichier. Un fichier existant est remplacé.
	 * Le dossier est créé s'il n'existe pas.
	 * Rien n'est écrit si l'affectation est incomplète.
	 *
	 * @param groupe le groupe décrit
	 * @param affectation la solution à enregistrer
	 * @param chemin le chemin, relatif ou absolu, du fichier à écrire
	 * @throws IllegalArgumentException si une personne du groupe n'a pas de chambre dans l'affectation
	 * @throws IOException si le dossier ou le fichier ne peut pas être créé, ou si l'écriture échoue
	 */
	public void sauvegarder(Groupe groupe, Affectation affectation, String chemin) throws IOException {
		String contenu = construireTexte(groupe, affectation);
		Path cible = Path.of(chemin);
		Path parent = cible.getParent();
		if (parent != null) {
			Files.createDirectories(parent);
		}
		Path temporaire = Files.createTempFile(
				parent != null ? parent : Path.of("."),
				".tmp_solution_",
				".txt");
		try {
			try (Writer sortie = Files.newBufferedWriter(temporaire, StandardCharsets.UTF_8)) {
				sortie.write(contenu);
			}
			Files.move(temporaire, cible,
					java.nio.file.StandardCopyOption.REPLACE_EXISTING,
					java.nio.file.StandardCopyOption.ATOMIC_MOVE);
		} catch (java.nio.file.AtomicMoveNotSupportedException e) {
			Files.move(temporaire, cible, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
		} finally {
			Files.deleteIfExists(temporaire);
		}
	}

	/**
	 * Construit le contenu du fichier, sans l'écrire.
	 *
	 * @param groupe le groupe décrit
	 * @param affectation la solution à enregistrer
	 * @return le texte complet du fichier
	 * @throws IllegalArgumentException si une personne du groupe n'a pas de chambre dans l'affectation
	 */
	public String construireTexte(Groupe groupe, Affectation affectation) {
		verifierComplete(groupe, affectation);
		List<Personne> personnes = groupe.getPersonnes();
		StringBuilder texte = new StringBuilder();

		for (Personne p : personnes)
			ajouterLigne(texte, "personne", p.getNom());
		for (Chambre c : groupe.getChambres())
			ajouterLigne(texte, "chambre", c.getNom());

		// chaque relation est écrite une seule fois : on ne garde que les couples (i, j) avec i < j
		for (int i = 0; i < personnes.size(); i++) {
			for (int j = i + 1; j < personnes.size(); j++) {
				if (personnes.get(i).aPourEnnemi(personnes.get(j)))
					ajouterLigne(texte, "deteste", personnes.get(i).getNom(), personnes.get(j).getNom());
			}
		}

		for (Personne p : personnes) {
			List<Chambre> preferences = p.getPreferencesOrdonnees();
			String[] arguments = new String[preferences.size() + 1];
			arguments[0] = p.getNom();
			for (int k = 0; k < preferences.size(); k++)
				arguments[k + 1] = preferences.get(k).getNom();
			ajouterLigne(texte, "preferences", arguments);
		}

		for (Personne p : personnes)
			ajouterLigne(texte, "affectation", p.getNom(), affectation.getChambre(p).getNom());
		ajouterLigne(texte, "cout", String.valueOf(groupe.cout(affectation)));
		return texte.toString();
	}

	/**
	 * Vérifie que chaque personne du groupe a une chambre dans l'affectation.
	 *
	 * @param groupe le groupe
	 * @param affectation l'affectation à vérifier
	 * @throws IllegalArgumentException sinon
	 */
	private void verifierComplete(Groupe groupe, Affectation affectation) {
		for (Personne p : groupe.getPersonnes()) {
			if (affectation.getChambre(p) == null)
				throw new IllegalArgumentException(
						"La personne " + p + " n'a pas de chambre : l'affectation est incomplète.");
		}
	}

	/**
	 * Ajoute une ligne « motCle(arg1,arg2,...). » au texte.
	 *
	 * @param texte le texte à compléter
	 * @param motCle le mot-clé de la ligne
	 * @param arguments les arguments, écrits entre parenthèses
	 */
	private void ajouterLigne(StringBuilder texte, String motCle, String... arguments) {
		texte.append(motCle).append('(').append(String.join(",", arguments)).append(").").append(FIN_DE_LIGNE);
	}
}