package voyage.appli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.FileNotFoundException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import voyage.algo.GroupesDeTest;
import voyage.algo.Solveur;
import voyage.algo.SolveurAmeliore;
import voyage.io.FormatFichierException;
import voyage.modele.Affectation;
import voyage.modele.Groupe;

/**
 * Tests de la classe {@link Session}, sur la Figure 1 du sujet : l'affectation naïve est
 * A:1 B:3 C:2 D:4 (coût 2) et le coût minimal est 1.
 */
class SessionTest {

	/** Dossier temporaire fourni par JUnit. */
	@TempDir
	Path dossier;

	private Groupe groupe;

	/** Solveur de remplacement qui ne cherche rien : il renvoie toujours l'affectation naïve. */
	private static final Solveur SOLVEUR_NEUTRE = Groupe::affectationNaive;

	@BeforeEach
	void preparer() {
		groupe = GroupesDeTest.figure1();
	}

	/** Construit une affectation à partir de paires (personne, chambre). */
	private Affectation affectation(String... paires) {
		Affectation aff = new Affectation();
		for (int i = 0; i < paires.length; i += 2)
			aff.affecter(groupe.getPersonne(paires[i]), groupe.getChambre(paires[i + 1]));
		return aff;
	}

	// --------------------------------------------------------------- affectation

	@Test
	@DisplayName("L'affectation de départ est l'affectation naïve, de coût 2")
	void affectationInitiale() {
		Session s = new Session(groupe, SOLVEUR_NEUTRE, null);
		assertEquals("A:1\nB:3\nC:2\nD:4\n", s.getAffectation().toString());
		assertEquals(2, s.getCout());
		assertEquals("[B, C]", s.getJaloux().toString());
	}

	@Test
	@DisplayName("Modifier l'affectation renvoyée ne modifie pas la session")
	void copieProtegee() {
		Session s = new Session(groupe, SOLVEUR_NEUTRE, null);
		s.getAffectation().echanger(groupe.getPersonne("A"), groupe.getPersonne("B"));
		assertEquals("A:1\nB:3\nC:2\nD:4\n", s.getAffectation().toString());
	}

	@Test
	@DisplayName("Échanger B et C donne la Figure 2 du sujet, de coût 1")
	void echanger() {
		Session s = new Session(groupe, SOLVEUR_NEUTRE, null);
		s.echanger("B", "C");
		assertEquals("A:1\nB:2\nC:3\nD:4\n", s.getAffectation().toString());
		assertEquals(1, s.getCout());
	}

	@Test
	@DisplayName("Un échange avec une personne inconnue ou la même personne est refusé")
	void echangeInvalide() {
		Session s = new Session(groupe, SOLVEUR_NEUTRE, null);
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> s.echanger("A", "Z"));
		assertTrue(e.getMessage().contains("Z"));
		assertThrows(IllegalArgumentException.class, () -> s.echanger("Z", "A"));
		assertThrows(IllegalArgumentException.class, () -> s.echanger("A", "A"));
		assertEquals("A:1\nB:3\nC:2\nD:4\n", s.getAffectation().toString());
	}

	// ----------------------------------------------------------------- résolution

	@Test
	@DisplayName("La résolution automatique atteint le coût optimal 1")
	void resoudre() {
		Session s = new Session(groupe, new SolveurAmeliore(1, 1000, new Random(1)), null);
		assertEquals(1, s.resoudre());
		assertEquals(1, s.getCout());
	}

	@Test
	@DisplayName("Une solution moins bonne que l'actuelle ne la remplace pas")
	void solutionPireIgnoree() {
		Solveur mauvais = g -> affectation("A", "4", "B", "3", "C", "2", "D", "1"); // coût 3
		Session s = new Session(groupe, mauvais, null);
		assertEquals(2, s.resoudre());
		assertEquals("A:1\nB:3\nC:2\nD:4\n", s.getAffectation().toString());
	}

	@Test
	@DisplayName("Une solution strictement meilleure remplace l'actuelle")
	void solutionMeilleureAdoptee() {
		Solveur bon = g -> affectation("A", "1", "B", "2", "C", "3", "D", "4"); // coût 1
		Session s = new Session(groupe, bon, null);
		assertEquals(1, s.resoudre());
		assertEquals("A:1\nB:2\nC:3\nD:4\n", s.getAffectation().toString());
	}

	@Test
	@DisplayName("Une bonne solution trouvée à la main n'est pas écrasée par la résolution")
	void echangeManuelConserve() {
		Session s = new Session(groupe, SOLVEUR_NEUTRE, null);
		s.echanger("B", "C"); // coût 1
		assertEquals(1, s.resoudre());
		assertEquals("A:1\nB:2\nC:3\nD:4\n", s.getAffectation().toString());
	}

	// ----------------------------------------------------------------- sauvegarde

	@Test
	@DisplayName("La sauvegarde écrit l'affectation actuelle et son coût")
	void sauvegarder() throws Exception {
		Session s = new Session(groupe, SOLVEUR_NEUTRE, dossier.resolve("groupe.txt").toString());
		Path sortie = dossier.resolve("solution.txt");
		s.sauvegarder(sortie.toString());
		String contenu = Files.readString(sortie);
		assertTrue(contenu.contains("affectation(B,3)."));
		assertTrue(contenu.endsWith("cout(2).\n"));
	}

	@Test
	@DisplayName("La sauvegarde sur le fichier du groupe est refusée, même écrit autrement")
	void sauvegardeSurLeFichierDuGroupe() throws Exception {
		Path fichierGroupe = dossier.resolve("groupe.txt");
		Files.writeString(fichierGroupe, GroupesDeTest.FIGURE1_FICHIER);
		Session s = new Session(groupe, SOLVEUR_NEUTRE, fichierGroupe.toString());

		assertThrows(IllegalArgumentException.class, () -> s.sauvegarder(fichierGroupe.toString()));
		String autreEcriture = dossier.toString() + "/./sous/../groupe.txt";
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> s.verifierCheminSauvegarde(autreEcriture));
		assertTrue(e.getMessage().contains("différent"));
		assertEquals(GroupesDeTest.FIGURE1_FICHIER, Files.readString(fichierGroupe));
	}

	@Test
	@DisplayName("Un nom de fichier vide ou invalide est refusé")
	void nomInvalide() {
		Session s = new Session(groupe, SOLVEUR_NEUTRE, null);
		assertThrows(IllegalArgumentException.class, () -> s.sauvegarder(""));
		assertThrows(IllegalArgumentException.class, () -> s.sauvegarder("   "));
		assertThrows(IllegalArgumentException.class, () -> s.sauvegarder(null));
		assertThrows(IllegalArgumentException.class, () -> s.sauvegarder("nom\0invalide"));
	}

	@Test
	@DisplayName("Un dossier inexistant lève FileNotFoundException")
	void dossierInexistant() {
		Session s = new Session(groupe, SOLVEUR_NEUTRE, null);
		String chemin = dossier.resolve("absent").resolve("solution.txt").toString();
		assertThrows(FileNotFoundException.class, () -> s.sauvegarder(chemin));
	}

	// ------------------------------------------------------------ depuis un fichier

	@Test
	@DisplayName("Une session se crée depuis un fichier et refuse d'écraser ce fichier")
	void depuisFichier() throws Exception {
		Path fichier = dossier.resolve("groupe.txt");
		Files.writeString(fichier, GroupesDeTest.FIGURE1_FICHIER);
		Session s = Session.depuisFichier(fichier.toString());
		assertEquals(4, s.getGroupe().getNbPersonnes());
		assertEquals(2, s.getCout());
		assertThrows(IllegalArgumentException.class, () -> s.sauvegarder(fichier.toString()));
	}

	@Test
	@DisplayName("Un fichier introuvable lève FileNotFoundException")
	void fichierIntrouvable() {
		String chemin = dossier.resolve("absent.txt").toString();
		assertThrows(FileNotFoundException.class, () -> Session.depuisFichier(chemin));
	}

	@Test
	@DisplayName("Un fichier invalide lève une erreur de format avec la ligne")
	void fichierInvalide() throws Exception {
		Path fichier = dossier.resolve("invalide.txt");
		Files.writeString(fichier, "personne(A).\npersonne(B)\n");
		FormatFichierException e = assertThrows(FormatFichierException.class, () -> Session.depuisFichier(fichier.toString()));
		assertEquals(2, e.getNumeroLigne());
	}

	// ---------------------------------------------------------------- paramètres

	@Test
	@DisplayName("Un groupe qui n'est pas prêt ou des paramètres absents sont refusés")
	void parametresInvalides() {
		Groupe pasPret = new Groupe();
		pasPret.ajouterPersonne("X");
		pasPret.ajouterChambre("1");
		assertThrows(IllegalStateException.class, () -> new Session(pasPret, SOLVEUR_NEUTRE, null));
		assertThrows(IllegalArgumentException.class, () -> new Session(null, SOLVEUR_NEUTRE, null));
		assertThrows(IllegalArgumentException.class, () -> new Session(groupe, null, null));
	}

	@Test
	@DisplayName("Sans fichier de groupe (mode manuel), toute sauvegarde valide est acceptée")
	void modeManuel() throws Exception {
		Session s = new Session(groupe, SOLVEUR_NEUTRE, null);
		Path sortie = dossier.resolve("manuel.txt");
		s.sauvegarder(sortie.toString());
		assertTrue(Files.exists(sortie));
		assertFalse(Files.readString(sortie).isEmpty());
	}
}