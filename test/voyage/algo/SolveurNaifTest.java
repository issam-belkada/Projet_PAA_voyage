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

/**
 * Tests de la classe {@link SolveurNaif}.
 */
class SolveurNaifTest {

	/** Vérifie que chaque personne a une chambre et que chaque chambre est utilisée une fois. */
	private void verifierAffectationValide(Groupe g, Affectation aff) {
		assertEquals(g.getNbPersonnes(), aff.taille());
		for (Chambre c : g.getChambres())
			assertFalse(aff.estLibre(c), "la chambre " + c + " n'est attribuée à personne");
	}

	@Test
	@DisplayName("Sans essai, le résultat est l'affectation naïve")
	void sansEssai() {
		Groupe g = GroupesDeTest.figure1();
		Affectation aff = new SolveurNaif(0, new Random(1)).resoudre(g);
		assertEquals(g.affectationNaive(), aff);
		assertEquals(2, g.cout(aff));
	}

	@Test
	@DisplayName("Sur la Figure 1, assez d'essais trouvent le coût optimal 1")
	void figure1TrouveLOptimum() {
		Groupe g = GroupesDeTest.figure1();
		Affectation aff = new SolveurNaif(200, new Random(42)).resoudre(g);
		assertEquals(1, g.cout(aff));
		verifierAffectationValide(g, aff);
	}

	@Test
	@DisplayName("Le résultat n'est jamais pire que l'affectation naïve")
	void jamaisPireQueLaNaive() {
		for (int n = 2; n <= 12; n++) {
			for (long graine = 1; graine <= 10; graine++) {
				Groupe g = GroupesDeTest.aleatoire(n, 0.4, graine);
				Affectation aff = new SolveurNaif(300, new Random(graine)).resoudre(g);
				assertTrue(g.cout(aff) <= g.cout(g.affectationNaive()),
						"n=" + n + ", graine=" + graine + " : le coût a augmenté");
				verifierAffectationValide(g, aff);
			}
		}
	}

	@Test
	@DisplayName("Avec la même graine, le résultat est identique")
	void reproductible() {
		Groupe g = GroupesDeTest.aleatoire(10, 0.4, 5);
		Affectation a = new SolveurNaif(300, new Random(7)).resoudre(g);
		Affectation b = new SolveurNaif(300, new Random(7)).resoudre(g);
		assertEquals(a, b);
	}

	@Test
	@DisplayName("Sans aucune relation, l'affectation naïve est conservée")
	void sansRelation() {
		Groupe g = GroupesDeTest.aleatoire(6, 0.0, 3);
		Affectation aff = new SolveurNaif(100, new Random(1)).resoudre(g);
		assertEquals(g.affectationNaive(), aff);
		assertEquals(0, g.cout(aff));
	}

	@Test
	@DisplayName("Un groupe d'une seule personne est résolu sans erreur")
	void personneSeule() {
		Groupe g = new Groupe();
		g.ajouterPersonne("X");
		g.ajouterChambre("1");
		g.definirPreferences("X", List.of("1"));
		Affectation aff = new SolveurNaif(10, new Random(1)).resoudre(g);
		assertEquals(0, g.cout(aff));
	}

	@Test
	@DisplayName("La résolution ne modifie pas le groupe")
	void groupeInchange() {
		Groupe g = GroupesDeTest.figure1();
		String avant = g.getPersonnes() + " " + g.getChambres() + " " + g.getPersonne("B").getEnnemis().size();
		new SolveurNaif(100, new Random(1)).resoudre(g);
		String apres = g.getPersonnes() + " " + g.getChambres() + " " + g.getPersonne("B").getEnnemis().size();
		assertEquals(avant, apres);
	}

	@Test
	@DisplayName("Un groupe qui n'est pas prêt est refusé")
	void groupePasPret() {
		Groupe g = new Groupe();
		g.ajouterPersonne("X");
		g.ajouterChambre("1");
		SolveurNaif solveur = new SolveurNaif(10, new Random(1));
		assertThrows(IllegalStateException.class, () -> solveur.resoudre(g));
	}

	@Test
	@DisplayName("Des paramètres invalides sont refusés")
	void parametresInvalides() {
		assertThrows(IllegalArgumentException.class, () -> new SolveurNaif(-1, new Random(1)));
		assertThrows(IllegalArgumentException.class, () -> new SolveurNaif(10, null));
	}
}