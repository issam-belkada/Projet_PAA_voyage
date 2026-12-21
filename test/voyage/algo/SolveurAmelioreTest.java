package voyage.algo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import voyage.modele.Affectation;
import voyage.modele.Chambre;
import voyage.modele.Groupe;
import voyage.modele.Personne;

/**
 * Tests de la classe {@link SolveurAmeliore}, phase 1 seule (descente par meilleur échange).
 * Le budget de la phase 2 est fixé à 0 pour l'isoler ; voir {@link SolveurAmelioreExactTest} pour la phase 2.
 */
class SolveurAmelioreTest {

	/** Vérifie que chaque personne a une chambre et que chaque chambre est utilisée une fois. */
	private void verifierAffectationValide(Groupe g, Affectation aff) {
		assertEquals(g.getNbPersonnes(), aff.taille());
		for (Chambre c : g.getChambres())
			assertFalse(aff.estLibre(c), "la chambre " + c + " n'est attribuée à personne");
	}

	@Test
	@DisplayName("Sur la Figure 1, la descente depuis la naïve donne A:1 B:2 C:3 D:4 (coût 1)")
	void figure1() {
		Groupe g = GroupesDeTest.figure1();
		Affectation aff = new SolveurAmeliore(1, 0, new Random(1)).resoudre(g);
		assertEquals("A:1\nB:2\nC:3\nD:4\n", aff.toString());
		assertEquals(1, g.cout(aff));
	}

	@Test
	@DisplayName("Le premier essai part de la naïve : sans redémarrage, la graine ne compte pas")
	void unSeulEssaiSansHasard() {
		Groupe g = GroupesDeTest.aleatoire(12, 0.4, 3);
		Affectation a = new SolveurAmeliore(1, 0, new Random(1)).resoudre(g);
		Affectation b = new SolveurAmeliore(1, 0, new Random(2)).resoudre(g);
		assertEquals(a, b);
	}

	@Test
	@DisplayName("Avec la même graine, le résultat est identique")
	void reproductible() {
		Groupe g = GroupesDeTest.aleatoire(12, 0.4, 5);
		Affectation a = new SolveurAmeliore(10, 0, new Random(7)).resoudre(g);
		Affectation b = new SolveurAmeliore(10, 0, new Random(7)).resoudre(g);
		assertEquals(a, b);
	}

	@Test
	@DisplayName("Le résultat n'est jamais pire que la descente partie de la naïve")
	void jamaisPireQueLaPremiereDescente() {
		Random graines = new Random(99);
		for (int n = 2; n <= 14; n++) {
			Groupe g = GroupesDeTest.aleatoire(n, 0.4, graines.nextLong());
			Affectation premiere = new SolveurAmeliore(1, 0, new Random(1)).resoudre(g);
			Affectation avecRedemarrages = new SolveurAmeliore(10, 0, new Random(graines.nextLong())).resoudre(g);
			assertTrue(g.cout(avecRedemarrages) <= g.cout(premiere), "n=" + n + " : les redémarrages ont aggravé le coût");
			verifierAffectationValide(g, avecRedemarrages);
		}
	}

	@Test
	@DisplayName("Le résultat est un minimum local : aucun échange ne fait baisser le coût")
	void minimumLocal() {
		Random graines = new Random(5);
		for (int n = 3; n <= 12; n++) {
			Groupe g = GroupesDeTest.aleatoire(n, 0.5, graines.nextLong());
			Affectation aff = new SolveurAmeliore(5, 0, new Random(graines.nextLong())).resoudre(g);
			int cout = g.cout(aff);
			List<Personne> personnes = g.getPersonnes();
			for (int i = 0; i < n; i++) {
				for (int j = i + 1; j < n; j++) {
					Affectation test = aff.copier();
					test.echanger(personnes.get(i), personnes.get(j));
					assertTrue(g.cout(test) >= cout,
							"n=" + n + " : l'échange " + personnes.get(i) + "/" + personnes.get(j) + " améliore encore");
				}
			}
		}
	}

	@Test
	@DisplayName("Un coût nul arrête la recherche : groupe sans relation")
	void sansRelation() {
		Groupe g = GroupesDeTest.aleatoire(8, 0.0, 3);
		Affectation aff = new SolveurAmeliore(50, 0, new Random(1)).resoudre(g);
		assertEquals(0, g.cout(aff));
		assertEquals(g.affectationNaive(), aff);
	}

	@Test
	@DisplayName("Un groupe d'une seule personne est résolu sans erreur")
	void personneSeule() {
		Groupe g = new Groupe();
		g.ajouterPersonne("X");
		g.ajouterChambre("1");
		g.definirPreferences("X", List.of("1"));
		assertEquals(0, g.cout(new SolveurAmeliore(3, 0, new Random(1)).resoudre(g)));
	}

	@Test
	@DisplayName("En moyenne, il fait mieux que l'algorithme du sujet à effort comparable")
	void meilleurQueLeNaifEnMoyenne() {
		Random graines = new Random(2026);
		int sommeAmeliore = 0;
		int sommeNaif = 0;
		for (int t = 0; t < 60; t++) {
			Groupe g = GroupesDeTest.aleatoire(14, 0.4, graines.nextLong());
			sommeAmeliore += g.cout(new SolveurAmeliore(10, 0, new Random(graines.nextLong())).resoudre(g));
			sommeNaif += g.cout(new SolveurNaif(1000, new Random(graines.nextLong())).resoudre(g));
		}
		assertTrue(sommeAmeliore <= sommeNaif,
				"coût total amélioré " + sommeAmeliore + " contre " + sommeNaif + " pour l'algorithme du sujet");
	}

	@Test
	@DisplayName("Un groupe qui n'est pas prêt est refusé")
	void groupePasPret() {
		Groupe g = new Groupe();
		g.ajouterPersonne("X");
		g.ajouterChambre("1");
		SolveurAmeliore solveur = new SolveurAmeliore(3, 0, new Random(1));
		assertThrows(IllegalStateException.class, () -> solveur.resoudre(g));
	}

	@Test
	@DisplayName("Des paramètres invalides sont refusés")
	void parametresInvalides() {
		assertThrows(IllegalArgumentException.class, () -> new SolveurAmeliore(0, 0, new Random(1)));
		assertThrows(IllegalArgumentException.class, () -> new SolveurAmeliore(5, 0, null));
		assertThrows(IllegalArgumentException.class, () -> new SolveurAmeliore(5, -1, new Random(1)));
	}

	@Test
	@DisplayName("La force brute de référence retrouve le coût minimal 1 de la Figure 1")
	void forceBruteFigure1() {
		assertEquals(1, ForceBrute.coutMinimal(GroupesDeTest.figure1()));
	}
}