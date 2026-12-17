package voyage.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests de la classe {@link Groupe}, sur l'exemple du sujet (Figure 1) :
 * quatre personnes A, B, C, D ; B n'aime personne.
 */
class GroupeTest {

	private Groupe groupe;

	/** Construit le groupe de la Figure 1 du sujet de la partie 1. */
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
	}

	/**
	 * Construit une affectation à partir de paires (personne, chambre).
	 * Exemple : affectation("A", "1", "B", "2").
	 */
	private Affectation affectation(String... paires) {
		Affectation aff = new Affectation();
		for (int i = 0; i < paires.length; i += 2)
			aff.affecter(groupe.getPersonne(paires[i]), groupe.getChambre(paires[i + 1]));
		return aff;
	}

	// ------------------------------------------------------------------ coût

	@Test
	@DisplayName("Figure 2 du sujet : coût 1, seule B est jalouse")
	void coutFigure2() {
		Affectation aff = affectation("A", "1", "B", "2", "C", "3", "D", "4");
		assertEquals(1, groupe.cout(aff));
		assertEquals(List.of(groupe.getPersonne("B")), groupe.personnesJalouses(aff));
	}

	@Test
	@DisplayName("Figure 3 du sujet : coût 2, A et D sont jalouses")
	void coutFigure3() {
		Affectation aff = affectation("A", "2", "B", "1", "C", "3", "D", "4");
		assertEquals(2, groupe.cout(aff));
		assertEquals(List.of(groupe.getPersonne("A"), groupe.getPersonne("D")),
				groupe.personnesJalouses(aff));
	}

	@Test
	@DisplayName("Une personne jalouse de plusieurs voisins ne compte qu'une fois")
	void jalouseDePlusieursComptePourUne() {
		// Figure 2 : B envie A (chambre 1) et C (chambre 3), mais compte pour 1
		Affectation aff = affectation("A", "1", "B", "2", "C", "3", "D", "4");
		assertTrue(groupe.estJalouse(aff, groupe.getPersonne("B")));
		assertEquals(1, groupe.cout(aff));
	}

	@Test
	@DisplayName("Sans relation « ne s'aiment pas », personne n'est jaloux")
	void coutNulSansRelation() {
		Groupe g = new Groupe();
		g.ajouterPersonne("X");
		g.ajouterPersonne("Y");
		g.ajouterChambre("1");
		g.ajouterChambre("2");
		g.definirPreferences("X", List.of("1", "2"));
		g.definirPreferences("Y", List.of("1", "2"));
		Affectation aff = new Affectation();
		aff.affecter(g.getPersonne("X"), g.getChambre("2"));
		aff.affecter(g.getPersonne("Y"), g.getChambre("1"));
		assertEquals(0, g.cout(aff));
	}

	@Test
	@DisplayName("Une personne seule a toujours un coût nul")
	void personneSeule() {
		Groupe g = new Groupe();
		g.ajouterPersonne("X");
		g.ajouterChambre("1");
		g.definirPreferences("X", List.of("1"));
		assertEquals(0, g.cout(g.affectationNaive()));
	}

	@Test
	@DisplayName("estJalouse refuse une personne sans chambre")
	void estJalouseSansChambre() {
		Affectation vide = new Affectation();
		Personne b = groupe.getPersonne("B");
		assertThrows(IllegalArgumentException.class, () -> groupe.estJalouse(vide, b));
	}

	// ------------------------------------------------------ affectation naïve

	@Test
	@DisplayName("Affectation naïve : chacun prend sa meilleure chambre libre")
	void affectationNaive() {
		Affectation aff = groupe.affectationNaive();
		assertEquals("A:1\nB:3\nC:2\nD:4\n", aff.toString());
		assertEquals(2, groupe.cout(aff));
	}

	@Test
	@DisplayName("Affectation naïve : chaque chambre est utilisée une seule fois")
	void affectationNaiveComplete() {
		Affectation aff = groupe.affectationNaive();
		assertEquals(4, aff.taille());
		for (Chambre c : groupe.getChambres())
			assertFalse(aff.estLibre(c));
	}

	@Test
	@DisplayName("Affectation naïve refusée si des préférences manquent")
	void affectationNaiveSansPreferences() {
		Groupe g = new Groupe();
		g.ajouterPersonne("X");
		g.ajouterChambre("1");
		IllegalStateException e = assertThrows(IllegalStateException.class, g::affectationNaive);
		assertTrue(e.getMessage().contains("X"));
	}

	@Test
	@DisplayName("Affectation naïve refusée si personnes et chambres diffèrent en nombre")
	void affectationNaiveNombresDifferents() {
		Groupe g = new Groupe();
		g.ajouterPersonne("X");
		g.ajouterPersonne("Y");
		g.ajouterChambre("1");
		assertThrows(IllegalStateException.class, g::affectationNaive);
	}

	@Test
	@DisplayName("Affectation naïve refusée sur un groupe vide")
	void affectationNaiveGroupeVide() {
		assertThrows(IllegalStateException.class, () -> new Groupe().affectationNaive());
	}

	// ------------------------------------------------------------- relations

	@Test
	@DisplayName("La relation « ne s'aiment pas » est symétrique")
	void relationSymetrique() {
		Personne a = groupe.getPersonne("A");
		Personne b = groupe.getPersonne("B");
		assertTrue(a.aPourEnnemi(b));
		assertTrue(b.aPourEnnemi(a));
		assertFalse(a.aPourEnnemi(groupe.getPersonne("C")));
	}

	@Test
	@DisplayName("Une relation déjà définie est refusée, même dans l'autre sens")
	void relationEnDouble() {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> groupe.ajouterRelation("A", "B"));
		assertTrue(e.getMessage().contains("déjà"));
		assertThrows(IllegalArgumentException.class, () -> groupe.ajouterRelation("B", "A"));
	}

	@Test
	@DisplayName("Une relation d'une personne avec elle-même est refusée")
	void autoRelation() {
		assertThrows(IllegalArgumentException.class, () -> groupe.ajouterRelation("A", "A"));
	}

	@Test
	@DisplayName("Une relation avec une personne inconnue est refusée")
	void relationPersonneInconnue() {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> groupe.ajouterRelation("A", "Z"));
		assertTrue(e.getMessage().contains("Z"));
	}

	// --------------------------------------------------- personnes et chambres

	@Test
	@DisplayName("Une personne ou une chambre en double est refusée")
	void doublons() {
		assertThrows(IllegalArgumentException.class, () -> groupe.ajouterPersonne("A"));
		assertThrows(IllegalArgumentException.class, () -> groupe.ajouterChambre("1"));
	}

	@Test
	@DisplayName("Les noms sont sensibles à la casse")
	void casse() {
		Personne minuscule = groupe.ajouterPersonne("a");
		assertEquals("a", minuscule.getNom());
		assertEquals(5, groupe.getNbPersonnes());
	}

	@Test
	@DisplayName("Les personnes et les chambres sont listées dans l'ordre d'ajout")
	void ordreDAjout() {
		assertEquals("[A, B, C, D]", groupe.getPersonnes().toString());
		assertEquals("[1, 2, 3, 4]", groupe.getChambres().toString());
		assertEquals(4, groupe.getNbChambres());
	}

	@Test
	@DisplayName("Les listes renvoyées ne sont pas modifiables")
	void listesNonModifiables() {
		assertThrows(UnsupportedOperationException.class, () -> groupe.getPersonnes().clear());
		assertThrows(UnsupportedOperationException.class, () -> groupe.getChambres().clear());
	}

	@Test
	@DisplayName("Un nom inconnu renvoie null")
	void rechercheInconnue() {
		assertNull(groupe.getPersonne("Z"));
		assertNull(groupe.getChambre("9"));
	}

	// ------------------------------------------------------------ préférences

	@Test
	@DisplayName("Des préférences trop courtes sont refusées")
	void preferencesTropCourtes() {
		assertThrows(IllegalArgumentException.class,
				() -> groupe.definirPreferences("A", List.of("1", "2")));
	}

	@Test
	@DisplayName("Une chambre inconnue dans les préférences est refusée")
	void preferencesChambreInconnue() {
		assertThrows(IllegalArgumentException.class,
				() -> groupe.definirPreferences("A", List.of("1", "2", "3", "9")));
	}

	@Test
	@DisplayName("Une chambre répétée dans les préférences est refusée")
	void preferencesChambreRepetee() {
		assertThrows(IllegalArgumentException.class,
				() -> groupe.definirPreferences("A", List.of("1", "1", "3", "4")));
	}

	@Test
	@DisplayName("Des préférences pour une personne inconnue sont refusées")
	void preferencesPersonneInconnue() {
		assertThrows(IllegalArgumentException.class,
				() -> groupe.definirPreferences("Z", List.of("1", "2", "3", "4")));
	}

	@Test
	@DisplayName("Une saisie invalide ne modifie pas les anciennes préférences")
	void preferencesInvalidesConserventLAncien() {
		Personne a = groupe.getPersonne("A");
		List<Chambre> avant = List.copyOf(a.getPreferencesOrdonnees());
		assertThrows(IllegalArgumentException.class,
				() -> groupe.definirPreferences("A", List.of("1", "1", "3", "4")));
		assertEquals(avant, a.getPreferencesOrdonnees());
	}

	@Test
	@DisplayName("verifierPreferences liste les personnes incomplètes")
	void verifierPreferences() {
		assertTrue(groupe.verifierPreferences().isEmpty());
		Groupe g = new Groupe();
		g.ajouterPersonne("X");
		g.ajouterPersonne("Y");
		g.ajouterChambre("1");
		g.ajouterChambre("2");
		g.definirPreferences("X", List.of("1", "2"));
		assertEquals("[Y]", g.verifierPreferences().toString());
	}
}