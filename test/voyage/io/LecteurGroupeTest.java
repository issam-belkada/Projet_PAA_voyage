package voyage.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.FileNotFoundException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import voyage.modele.Groupe;

/**
 * Tests de la classe {@link LecteurGroupe} : lecture d'un fichier valide et détection de
 * chaque type d'erreur, avec le numéro de ligne attendu.
 */
class LecteurGroupeTest {

	/** Dossier temporaire fourni par JUnit pour les tests qui écrivent de vrais fichiers. */
	@TempDir
	Path dossier;

	/** Assemble des lignes en un texte, une ligne par élément. */
	private static String fichier(String... lignes) {
		return String.join("\n", lignes) + "\n";
	}

	/** Deux personnes (A, B) et deux chambres (1, 2) : lignes 1 à 4. */
	private static final String[] BASE = { "personne(A).", "personne(B).", "chambre(1).", "chambre(2)." };

	/** Ajoute des lignes à la suite de BASE. */
	private static String baseAvec(String... suite) {
		String[] toutes = new String[BASE.length + suite.length];
		System.arraycopy(BASE, 0, toutes, 0, BASE.length);
		System.arraycopy(suite, 0, toutes, BASE.length, suite.length);
		return fichier(toutes);
	}

	private Groupe lire(String texte) throws Exception {
		return new LecteurGroupe().lire(new StringReader(texte));
	}

	/** Lit un texte invalide et renvoie l'erreur de format levée. */
	private FormatFichierException erreur(String texte) {
		return assertThrows(FormatFichierException.class, () -> lire(texte));
	}

	/** Vérifie la ligne signalée et la présence d'un extrait dans l'explication. */
	private void verifier(FormatFichierException e, int ligne, String extrait) {
		assertEquals(ligne, e.getNumeroLigne());
		assertTrue(e.getDetail().contains(extrait),
				"le message « " + e.getDetail() + " » devrait contenir « " + extrait + " »");
	}

	// ---------------------------------------------------------- fichiers valides

	@Test
	@DisplayName("Un fichier valide donne le groupe décrit")
	void fichierValide() throws Exception {
		Groupe g = lire(fichier(
				"personne(Alice).", "personne(Bob).", "personne(Chloe).",
				"chambre(salon).", "chambre(cave).", "chambre(grenier).",
				"deteste(Alice,Bob).", "deteste(Bob,Chloe).",
				"preferences(Alice,salon,cave,grenier).",
				"preferences(Bob,cave,salon,grenier).",
				"preferences(Chloe,grenier,salon,cave)."));
		assertEquals(3, g.getNbPersonnes());
		assertEquals(3, g.getNbChambres());
		assertTrue(g.getPersonne("Alice").aPourEnnemi(g.getPersonne("Bob")));
		assertTrue(g.getPersonne("Bob").aPourEnnemi(g.getPersonne("Alice")));
		assertTrue(g.getPersonne("Bob").aPourEnnemi(g.getPersonne("Chloe")));
		assertFalse(g.getPersonne("Alice").aPourEnnemi(g.getPersonne("Chloe")));
		assertEquals(0, g.getPersonne("Bob").rang(g.getChambre("cave")));
		assertEquals(2, g.getPersonne("Chloe").rang(g.getChambre("cave")));
		assertTrue(g.verifierPreferences().isEmpty());
		assertEquals(3, g.affectationNaive().taille());
	}

	@Test
	@DisplayName("Les noms du sujet, avec des soulignés, sont acceptés")
	void exempleDuSujet() throws Exception {
		Groupe g = lire(fichier(
				"personne(nom_personne_1).", "personne(nom_personne_2).",
				"chambre(nom_chambre_1).", "chambre(nom_chambre_2).",
				"deteste(nom_personne_1,nom_personne_2).",
				"preferences(nom_personne_1,nom_chambre_1,nom_chambre_2).",
				"preferences(nom_personne_2,nom_chambre_2,nom_chambre_1)."));
		assertEquals(2, g.getNbPersonnes());
	}

	@Test
	@DisplayName("Un groupe sans aucune relation « deteste » est valide")
	void sansRelation() throws Exception {
		Groupe g = lire(baseAvec("preferences(A,1,2).", "preferences(B,2,1)."));
		assertTrue(g.getPersonne("A").getEnnemis().isEmpty());
	}

	@Test
	@DisplayName("Les lignes vides et les espaces autour des éléments sont ignorés")
	void lignesVidesEtEspaces() throws Exception {
		Groupe g = lire(fichier("", "  personne( A ) .  ", "personne(B).", "", "chambre(1).", "chambre(2).",
				"preferences( A , 1 , 2 ).", "preferences(B,2,1)."));
		assertEquals(2, g.getNbPersonnes());
		assertEquals(0, g.getPersonne("A").rang(g.getChambre("1")));
	}

	@Test
	@DisplayName("Les lettres accentuées sont acceptées dans les noms")
	void nomsAccentues() throws Exception {
		Groupe g = lire(fichier("personne(Zoé).", "chambre(Étage1).", "preferences(Zoé,Étage1)."));
		assertEquals("Zoé", g.getPersonne("Zoé").getNom());
	}

	// ------------------------------------------------------------------ syntaxe

	@Test
	@DisplayName("Un point final oublié est signalé à la bonne ligne")
	void pointManquant() {
		verifier(erreur(fichier("personne(A).", "personne(B)")), 2, "point");
	}

	@Test
	@DisplayName("Une ligne sans parenthèses est refusée")
	void sansParentheses() {
		verifier(erreur(fichier("personne A.")), 1, "forme attendue");
	}

	@Test
	@DisplayName("Deux définitions sur la même ligne sont refusées")
	void plusieursElementsParLigne() {
		verifier(erreur(fichier("personne(A).personne(B).")), 1, "forme attendue");
	}

	@Test
	@DisplayName("Un mot inconnu est refusé et cité dans le message")
	void motInconnu() {
		verifier(erreur(fichier("personne(A).", "ami(A).")), 2, "ami");
	}

	@Test
	@DisplayName("Un argument vide est refusé")
	void argumentVide() {
		verifier(erreur(baseAvec("deteste(A,).")), 5, "vide");
	}

	@Test
	@DisplayName("Un nom avec un caractère interdit est refusé et cité")
	void nomInvalide() {
		verifier(erreur(fichier("personne(Jean-Paul).")), 1, "Jean-Paul");
		verifier(erreur(fichier("personne(Jean Paul).")), 1, "Jean Paul");
	}

	// ------------------------------------------------------------------- ordre

	@Test
	@DisplayName("Une personne définie après une chambre est refusée")
	void personneApresChambre() {
		verifier(erreur(fichier("personne(A).", "chambre(1).", "personne(B).")), 3, "après");
	}

	@Test
	@DisplayName("Une relation définie après les préférences est refusée")
	void relationApresPreferences() {
		verifier(erreur(baseAvec("preferences(A,1,2).", "deteste(A,B).")), 6, "après");
	}

	// ------------------------------------------------ nombre d'arguments

	@Test
	@DisplayName("personne demande exactement 1 argument")
	void argumentsPersonne() {
		verifier(erreur(fichier("personne(A,B).")), 1, "1 argument");
	}

	@Test
	@DisplayName("deteste demande exactement 2 personnes")
	void argumentsDeteste() {
		verifier(erreur(baseAvec("deteste(A).")), 5, "2 personnes");
	}

	@Test
	@DisplayName("preferences demande la personne et toutes les chambres")
	void argumentsPreferences() {
		verifier(erreur(baseAvec("preferences(A,1).")), 5, "2 chambres");
	}

	// ---------------------------------------------------------------- doublons

	@Test
	@DisplayName("Une personne définie deux fois est refusée")
	void personneEnDouble() {
		verifier(erreur(fichier("personne(A).", "personne(A).")), 2, "déjà");
	}

	@Test
	@DisplayName("Une chambre définie deux fois est refusée")
	void chambreEnDouble() {
		verifier(erreur(fichier("personne(A).", "chambre(1).", "chambre(1).")), 3, "déjà");
	}

	@Test
	@DisplayName("La même relation dans l'autre sens est refusée")
	void relationInversee() {
		verifier(erreur(baseAvec("deteste(A,B).", "deteste(B,A).")), 6, "déjà");
	}

	@Test
	@DisplayName("La même relation écrite deux fois est refusée")
	void relationRepetee() {
		verifier(erreur(baseAvec("deteste(A,B).", "deteste(A,B).")), 6, "déjà");
	}

	@Test
	@DisplayName("Les préférences d'une personne définies deux fois sont refusées")
	void preferencesDeuxFois() {
		verifier(erreur(baseAvec("preferences(A,1,2).", "preferences(A,2,1).")), 6, "déjà");
	}

	// ------------------------------------------------ éléments non définis

	@Test
	@DisplayName("Une relation avec une personne inconnue est refusée")
	void relationPersonneInconnue() {
		verifier(erreur(baseAvec("deteste(A,Z).")), 5, "Z");
	}

	@Test
	@DisplayName("Une personne détestant elle-même est refusée")
	void autoRelation() {
		verifier(erreur(baseAvec("deteste(A,A).")), 5, "elle-même");
	}

	@Test
	@DisplayName("Des préférences pour une personne inconnue sont refusées")
	void preferencesPersonneInconnue() {
		verifier(erreur(baseAvec("preferences(Z,1,2).")), 5, "Z");
	}

	@Test
	@DisplayName("Des préférences avec une chambre inconnue sont refusées")
	void preferencesChambreInconnue() {
		verifier(erreur(baseAvec("preferences(A,1,9).")), 5, "9");
	}

	@Test
	@DisplayName("Des préférences avec une chambre répétée sont refusées")
	void preferencesChambreRepetee() {
		verifier(erreur(baseAvec("preferences(A,1,1).")), 5, "plusieurs");
	}

	// ----------------------------------------------- cohérence d'ensemble

	@Test
	@DisplayName("Un nombre de personnes différent du nombre de chambres est détecté à la première relation")
	void desequilibreDetecteEnCoursDeFichier() {
		verifier(erreur(fichier("personne(A).", "personne(B).", "chambre(1).", "deteste(A,B).")), 4,
				"2 personne(s) mais 1 chambre(s)");
	}

	@Test
	@DisplayName("Un déséquilibre sans autre ligne est détecté à la fin, sans numéro de ligne")
	void desequilibreEnFinDeFichier() {
		verifier(erreur(fichier("personne(A).", "personne(B).", "chambre(1).")), 0, "autant");
	}

	@Test
	@DisplayName("Des préférences manquantes sont listées à la fin du fichier")
	void preferencesManquantes() {
		FormatFichierException e = erreur(baseAvec("preferences(A,1,2)."));
		verifier(e, 0, "B");
		assertFalse(e.getDetail().contains("A,"));
	}

	@Test
	@DisplayName("Un fichier vide est refusé")
	void fichierVide() {
		verifier(erreur(""), 0, "personne");
		verifier(erreur(fichier("", "")), 0, "personne");
	}

	// --------------------------------------------------------------- messages

	@Test
	@DisplayName("Le message complet commence par « Ligne N : » quand une ligne est concernée")
	void messageAvecLigne() {
		FormatFichierException e = erreur(fichier("personne(A)"));
		assertTrue(e.getMessage().startsWith("Ligne 1 : "));
	}

	@Test
	@DisplayName("Le message n'a pas de numéro de ligne quand aucune ligne n'est concernée")
	void messageSansLigne() {
		FormatFichierException e = erreur("");
		assertFalse(e.getMessage().contains("Ligne"));
		assertTrue(Character.isUpperCase(e.getMessage().charAt(0)));
	}

	// ----------------------------------------------------------- vrais fichiers

	@Test
	@DisplayName("Un vrai fichier est lu à partir de son chemin")
	void lectureDepuisUnChemin() throws Exception {
		Path fichier = dossier.resolve("groupe.txt");
		Files.writeString(fichier, baseAvec("deteste(A,B).", "preferences(A,1,2).", "preferences(B,2,1)."));
		Groupe g = new LecteurGroupe().lire(fichier.toString());
		assertEquals(2, g.getNbPersonnes());
		assertTrue(g.getPersonne("A").aPourEnnemi(g.getPersonne("B")));
	}

	@Test
	@DisplayName("Un fichier introuvable lève FileNotFoundException")
	void fichierIntrouvable() {
		String chemin = dossier.resolve("inexistant.txt").toString();
		assertThrows(FileNotFoundException.class, () -> new LecteurGroupe().lire(chemin));
	}

	@Test
	@DisplayName("Un même lecteur peut servir plusieurs fois")
	void lecteurReutilisable() throws Exception {
		LecteurGroupe lecteur = new LecteurGroupe();
		assertThrows(FormatFichierException.class, () -> lecteur.lire(new StringReader("personne(A)\n")));
		Groupe g = lecteur.lire(new StringReader(fichier("personne(A).", "chambre(1).", "preferences(A,1).")));
		assertEquals(1, g.getNbPersonnes());
	}
}