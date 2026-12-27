package voyage.ui.console;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import voyage.algo.GroupesDeTest;

/**
 * Tests de {@link MenuConsole} : on lui fournit des saisies écrites à l'avance et on examine
 * ce qu'il affiche. Le groupe de départ est la Figure 1 du sujet.
 */
class MenuConsoleTest {

	@TempDir
	Path dossier;

	private Path fichierGroupe;
	private String affichage;

	@BeforeEach
	void preparer() throws Exception {
		fichierGroupe = dossier.resolve("groupe.txt");
		Files.writeString(fichierGroupe, GroupesDeTest.FIGURE1_FICHIER, StandardCharsets.UTF_8);
	}

	private static String saisies(String... lignes) {
		return String.join("\n", lignes) + "\n";
	}

	private int lancer(String saisies, String... args) {
		ByteArrayOutputStream tampon = new ByteArrayOutputStream();
		PrintStream sortie = new PrintStream(tampon, true, StandardCharsets.UTF_8);
		int code = new MenuConsole(new Scanner(saisies), sortie).demarrer(args);
		affichage = tampon.toString(StandardCharsets.UTF_8);
		return code;
	}

	private int compter(String extrait) {
		int total = 0;
		for (int i = affichage.indexOf(extrait); i >= 0; i = affichage.indexOf(extrait, i + 1)) {
			total++;
		}
		return total;
	}

	@Test
	@DisplayName("Fichier : l'option 1 affiche l'affectation, le coût et les jaloux")
	void afficherAffectation() {
		assertEquals(0, lancer(saisies("1", "4"), fichierGroupe.toString()));
		assertTrue(affichage.contains("Groupe chargé : 4 personne(s) et 4 chambre(s)."));
		assertTrue(affichage.contains("A:1\nB:3\nC:2\nD:4\n"));
		assertTrue(affichage.contains("Coût : 2 personne(s) jalouse(s) : B, C."));
	}

	@Test
	@DisplayName("Le menu propose uniquement les quatre options du sujet")
	void quatreOptions() {
		lancer(saisies("4"), fichierGroupe.toString());
		assertTrue(affichage.contains("1) afficher l'affectation actuelle"));
		assertTrue(affichage.contains("2) résolution automatique"));
		assertTrue(affichage.contains("3) sauvegarder la solution actuelle"));
		assertTrue(affichage.contains("4) fin"));
		assertFalse(affichage.contains("5)"));
	}

	@Test
	@DisplayName("Un choix hors du menu, du texte ou un nombre à virgule sont refusés puis redemandés")
	void choixInvalides() {
		assertEquals(0, lancer(saisies("7", "0", "abc", "1.5", "4"), fichierGroupe.toString()));
		assertEquals(2, compter("Réponse incorrecte : tapez un nombre entre 1 et 4."));
		assertEquals(2, compter("Ce n'est pas un nombre entier."));
		assertTrue(affichage.contains("Au revoir."));
	}

	@Test
	@DisplayName("Fichier : la résolution automatique affiche le coût obtenu")
	void resolutionAutomatique() {
		assertEquals(0, lancer(saisies("2", "1", "4"), fichierGroupe.toString()));
		assertTrue(affichage.contains("Meilleure solution trouvée. Coût : 1 (avant la recherche : 2)."));
		assertTrue(affichage.contains("A:1\nB:2\nC:3\nD:4\n"));
	}

	@Test
	@DisplayName("Fichier : la sauvegarde écrit la solution actuelle")
	void sauvegarde() throws Exception {
		Path sortie = dossier.resolve("solution.txt");
		assertEquals(0, lancer(saisies("2", "3", sortie.toString(), "4"), fichierGroupe.toString()));
		assertTrue(affichage.contains("Solution enregistrée"));
		String contenu = Files.readString(sortie, StandardCharsets.UTF_8);
		assertTrue(contenu.contains("affectation(B,2)."));
		assertTrue(contenu.endsWith("cout(1).\n"));
	}

	@Test
	@DisplayName("Un fichier existant n'est remplacé qu'après confirmation")
	void confirmationAvantRemplacement() throws Exception {
		Path sortie = dossier.resolve("solution.txt");
		Files.writeString(sortie, "ancien", StandardCharsets.UTF_8);
		lancer(saisies("3", sortie.toString(), "n", "4"), fichierGroupe.toString());
		assertTrue(affichage.contains("Sauvegarde annulée."));
		assertEquals("ancien", Files.readString(sortie, StandardCharsets.UTF_8));

		lancer(saisies("3", sortie.toString(), "peut-être", "o", "4"), fichierGroupe.toString());
		assertTrue(affichage.contains("Répondez par « o » (oui) ou « n » (non)."));
		assertTrue(Files.readString(sortie, StandardCharsets.UTF_8).contains("personne(A)."));
	}

	@Test
	@Timeout(value = 5, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
	@DisplayName("Si la saisie s'arrête pendant la confirmation, le fichier n'est pas remplacé")
	void finDeSaisiePendantConfirmation() throws Exception {
		Path sortie = dossier.resolve("solution.txt");
		Files.writeString(sortie, "ancien", StandardCharsets.UTF_8);
		assertEquals(0, lancer(saisies("3", sortie.toString()), fichierGroupe.toString()));
		assertTrue(affichage.contains("Sauvegarde annulée."));
		assertEquals("ancien", Files.readString(sortie, StandardCharsets.UTF_8));
	}

	@Test
	@DisplayName("Chaque saisie de texte est précédée d'une question")
	void questionsAffichees() throws Exception {
		Path sortie = dossier.resolve("solution.txt");
		Files.writeString(sortie, "ancien", StandardCharsets.UTF_8);
		lancer(saisies("3", sortie.toString(), "n", "4"), fichierGroupe.toString());
		assertTrue(affichage.contains("Nom du fichier de sauvegarde : "));
		assertTrue(affichage.contains("Le remplacer ? (o/n) : "));

		lancer(saisies("2", "1", "A", "B", "2", "A 1 2", "2", "B 2 1", "3", "1", "A", "B", "3"));
		assertEquals(2, compter("Première personne : "));
		assertEquals(2, compter("Seconde personne : "));
		assertEquals(2, compter("Personne puis chambres"));
	}

	@Test
	@DisplayName("La sauvegarde sur le fichier du groupe est refusée et ce fichier reste intact")
	void sauvegardeSurLeFichierDuGroupe() throws Exception {
		assertEquals(0, lancer(saisies("3", fichierGroupe.toString(), "4"), fichierGroupe.toString()));
		assertTrue(affichage.contains("doit être différent du fichier du groupe"));
		assertEquals(GroupesDeTest.FIGURE1_FICHIER, Files.readString(fichierGroupe, StandardCharsets.UTF_8));
	}

	@Test
	@DisplayName("Sauvegarde : dossier inexistant et nom vide sont signalés")
	void sauvegardeImpossible() {
		String chemin = dossier.resolve("absent").resolve("solution.txt").toString();
		assertEquals(0, lancer(saisies("3", chemin, "3", "", "4"), fichierGroupe.toString()));
		assertTrue(affichage.contains("Impossible de créer le fichier"));
		assertTrue(affichage.contains("Le nom du fichier ne peut pas être vide."));
	}

	@Test
	@DisplayName("Un fichier introuvable arrête le programme avec un message clair")
	void fichierIntrouvable() {
		String chemin = dossier.resolve("absent.txt").toString();
		assertEquals(1, lancer("", chemin));
		assertTrue(affichage.contains("est introuvable"));
	}

	@Test
	@DisplayName("Un fichier invalide arrête le programme en indiquant la ligne")
	void fichierInvalide() throws Exception {
		Path invalide = dossier.resolve("invalide.txt");
		Files.writeString(invalide, "personne(A).\npersonne(B)\n", StandardCharsets.UTF_8);
		assertEquals(1, lancer("", invalide.toString()));
		assertTrue(affichage.contains("n'est pas valide"));
		assertTrue(affichage.contains("Ligne 2 : il manque le point à la fin de la ligne."));
	}

	@Test
	@DisplayName("Plus d'un argument est refusé")
	void tropDArguments() {
		assertEquals(1, lancer("", "a.txt", "b.txt"));
		assertTrue(affichage.contains("Un seul argument est attendu"));
	}

	@Test
	@DisplayName("Si la saisie s'arrête brutalement, le programme se termine proprement")
	void finDeSaisie() {
		assertEquals(0, lancer(saisies("1"), fichierGroupe.toString()));
		assertTrue(affichage.contains("Fin de la saisie"));
	}

	@Test
	@DisplayName("Mode manuel : construction de la Figure 1, échange et décompte des jaloux")
	void modeManuelComplet() {
		String entree = saisies(
				"4",
				"1", "B", "A", "1", "B", "C", "1", "B", "D",
				"2", "A 1 2 3 4", "2", "B 1 3 2 4", "2", "C 3 2 1 4", "2", "D 1 4 2 3",
				"3",
				"2", "1", "B", "C", "2", "3");
		assertEquals(0, lancer(entree));
		assertTrue(affichage.contains("Affectation initiale :\nA:1\nB:3\nC:2\nD:4\n"));
		assertTrue(affichage.contains("Nombre de personnes jalouses : 2"));
		assertTrue(affichage.contains("Nombre de personnes jalouses : 1"));
		assertTrue(affichage.contains("A:1\nB:2\nC:3\nD:4\n"));
	}

	@Test
	@DisplayName("Mode manuel : la fin est refusée tant que des préférences manquent")
	void modeManuelPreferencesManquantes() {
		String entree = saisies("2", "3", "2", "A 1 2", "3", "2", "B 2 1", "3", "3");
		assertEquals(0, lancer(entree));
		assertEquals(2, compter("Préférences absentes ou incomplètes pour :"));
		assertTrue(affichage.contains("pour : A, B."));
		assertTrue(affichage.contains("pour : B."));
		assertTrue(affichage.contains("Affectation initiale :"));
	}

	@Test
	@DisplayName("Mode manuel : le nombre de personnes invalide est redemandé")
	void modeManuelNombreInvalide() {
		assertEquals(0, lancer(saisies("0", "27", "abc", "1.5", "1", "2", "A 1", "3", "3")));
		assertEquals(2, compter("Le nombre doit être compris entre 1 et 26."));
		assertEquals(2, compter("Ce n'est pas un nombre entier."));
		assertTrue(affichage.contains("Affectation initiale :\nA:1\n"));
	}

	@Test
	@DisplayName("Mode manuel : les erreurs de saisie sont signalées et la saisie continue")
	void modeManuelErreurs() {
		String entree = saisies(
				"2",
				"1", "A", "A",
				"1", "A", "Z",
				"1", "a", "b",
				"1", "B", "A",
				"2", "A 1",
				"2", "A 1 1",
				"2", "A 1 3",
				"2", "Z 1 2",
				"2", "",
				"2", "a 1 2",
				"2", "B 2 1",
				"3",
				"1", "A", "A",
				"1", "A", "Z",
				"3");
		assertEquals(0, lancer(entree));
		assertTrue(affichage.contains("Il faut deux personnes différentes."));
		assertTrue(affichage.contains("La personne Z n'existe pas."));
		assertTrue(affichage.contains("Relation ajoutée entre A et B."), "les minuscules doivent être acceptées");
		assertTrue(affichage.contains("La relation entre B et A est déjà définie."));
		assertTrue(affichage.contains("Il faut classer exactement 2 chambres pour A, mais 1 ont été données."));
		assertTrue(affichage.contains("La chambre 1 apparaît plusieurs fois."));
		assertTrue(affichage.contains("La chambre 3 n'existe pas."));
		assertTrue(affichage.contains("Il faut donner un nom de personne puis la liste des chambres."));
		assertTrue(affichage.contains("Préférences enregistrées pour A."));
	}
}