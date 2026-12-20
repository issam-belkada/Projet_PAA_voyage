package voyage.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.FileNotFoundException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import voyage.modele.Affectation;
import voyage.modele.Groupe;

/**
 * Tests de la classe {@link SauvegardeSolution}, sur l'exemple du sujet (Figure 1) :
 * quatre personnes A, B, C, D ; B n'aime personne.
 */
class SauvegardeSolutionTest {

	/** Dossier temporaire fourni par JUnit. */
	@TempDir
	Path dossier;

	private Groupe groupe;
	private SauvegardeSolution sauvegarde;

	@BeforeEach
	void preparer() {
		groupe = new Groupe();
		for (String nom : List.of("A", "B", "C", "D"))
			groupe.ajouterPersonne(nom);
		for (String nom : List.of("1", "2", "3", "4"))
			groupe.ajouterChambre(nom);
		groupe.ajouterRelation("B", "A");
		groupe.ajouterRelation("B", "C");
		groupe.ajouterRelation("B", "D");
		groupe.definirPreferences("A", List.of("1", "2", "3", "4"));
		groupe.definirPreferences("B", List.of("1", "3", "2", "4"));
		groupe.definirPreferences("C", List.of("3", "2", "1", "4"));
		groupe.definirPreferences("D", List.of("1", "4", "2", "3"));
		sauvegarde = new SauvegardeSolution();
	}

	/** Construit une affectation à partir de paires (personne, chambre). */
	private Affectation affectation(String... paires) {
		Affectation aff = new Affectation();
		for (int i = 0; i < paires.length; i += 2)
			aff.affecter(groupe.getPersonne(paires[i]), groupe.getChambre(paires[i + 1]));
		return aff;
	}

	/** Figure 3 du sujet : A:2 B:1 C:3 D:4, coût 2. */
	private Affectation figure3() {
		return affectation("A", "2", "B", "1", "C", "3", "D", "4");
	}

	@Test
	@DisplayName("Le texte produit contient le groupe, l'affectation et le coût, dans l'ordre")
	void texteComplet() {
		String attendu = String.join("\n",
				"personne(A).", "personne(B).", "personne(C).", "personne(D).",
				"chambre(1).", "chambre(2).", "chambre(3).", "chambre(4).",
				"deteste(A,B).", "deteste(B,C).", "deteste(B,D).",
				"preferences(A,1,2,3,4).", "preferences(B,1,3,2,4).",
				"preferences(C,3,2,1,4).", "preferences(D,1,4,2,3).",
				"affectation(A,2).", "affectation(B,1).", "affectation(C,3).", "affectation(D,4).",
				"cout(2).") + "\n";
		assertEquals(attendu, sauvegarde.construireTexte(groupe, figure3()));
	}

	@Test
	@DisplayName("Le coût écrit est celui de l'affectation (Figure 2 : 1)")
	void coutDeLaFigure2() {
		Affectation aff = affectation("A", "1", "B", "2", "C", "3", "D", "4");
		String texte = sauvegarde.construireTexte(groupe, aff);
		assertTrue(texte.endsWith("cout(1).\n"));
	}

	@Test
	@DisplayName("Chaque relation n'est écrite qu'une seule fois")
	void relationUneSeuleFois() {
		String texte = sauvegarde.construireTexte(groupe, figure3());
		assertEquals(3L, texte.lines().filter(l -> l.startsWith("deteste(")).count());
		assertFalse(texte.contains("deteste(B,A)."));
	}

	@Test
	@DisplayName("Un groupe sans relation ne produit aucune ligne deteste")
	void sansRelation() {
		Groupe g = new Groupe();
		g.ajouterPersonne("X");
		g.ajouterChambre("1");
		g.definirPreferences("X", List.of("1"));
		String texte = sauvegarde.construireTexte(g, g.affectationNaive());
		assertFalse(texte.contains("deteste"));
		assertTrue(texte.contains("affectation(X,1)."));
		assertTrue(texte.endsWith("cout(0).\n"));
	}

	@Test
	@DisplayName("Une affectation incomplète est refusée")
	void affectationIncomplete() {
		Affectation partielle = affectation("A", "1");
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> sauvegarde.construireTexte(groupe, partielle));
		assertTrue(e.getMessage().contains("B"));
	}

	@Test
	@DisplayName("Aucun fichier n'est créé quand l'affectation est incomplète")
	void aucunFichierSiIncomplete() {
		Path fichier = dossier.resolve("solution.txt");
		Affectation partielle = affectation("A", "1");
		assertThrows(IllegalArgumentException.class,
				() -> sauvegarde.sauvegarder(groupe, partielle, fichier.toString()));
		assertFalse(Files.exists(fichier));
	}

	@Test
	@DisplayName("Le fichier écrit contient exactement le texte construit")
	void ecritureDansUnFichier() throws Exception {
		Path fichier = dossier.resolve("solution.txt");
		sauvegarde.sauvegarder(groupe, figure3(), fichier.toString());
		assertEquals(sauvegarde.construireTexte(groupe, figure3()), Files.readString(fichier));
	}

	@Test
	@DisplayName("Un fichier existant est remplacé et non complété")
	void remplacementDuFichier() throws Exception {
		Path fichier = dossier.resolve("solution.txt");
		Files.writeString(fichier, "ancien contenu qui doit disparaître\n");
		sauvegarde.sauvegarder(groupe, figure3(), fichier.toString());
		assertFalse(Files.readString(fichier).contains("ancien"));
	}

	@Test
	@DisplayName("Les noms accentués sont écrits en UTF-8")
	void accents() throws Exception {
		Groupe g = new Groupe();
		g.ajouterPersonne("Zoé");
		g.ajouterChambre("Étage1");
		g.definirPreferences("Zoé", List.of("Étage1"));
		Path fichier = dossier.resolve("accents.txt");
		sauvegarde.sauvegarder(g, g.affectationNaive(), fichier.toString());
		assertTrue(Files.readString(fichier).contains("affectation(Zoé,Étage1)."));
	}

	@Test
	@DisplayName("Un dossier inexistant lève FileNotFoundException")
	void dossierInexistant() {
		String chemin = dossier.resolve("absent").resolve("solution.txt").toString();
		assertThrows(FileNotFoundException.class,
				() -> sauvegarde.sauvegarder(groupe, figure3(), chemin));
	}

	@Test
	@DisplayName("La partie « groupe » du fichier respecte le format et peut être relue")
	void partieGroupeRelisible() throws Exception {
		String texte = sauvegarde.construireTexte(groupe, figure3());
		StringBuilder descriptionDuGroupe = new StringBuilder();
		texte.lines().filter(l -> !l.startsWith("affectation(") && !l.startsWith("cout("))
				.forEach(l -> descriptionDuGroupe.append(l).append("\n"));
		Groupe relu = new LecteurGroupe().lire(new StringReader(descriptionDuGroupe.toString()));
		assertEquals(4, relu.getNbPersonnes());
		assertTrue(relu.getPersonne("B").aPourEnnemi(relu.getPersonne("D")));
		assertEquals(0, relu.getPersonne("D").rang(relu.getChambre("1")));
	}
}