package voyage.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests de la classe {@link Personne}.
 */
class PersonneTest {

	private Personne alice;
	private Chambre c1;
	private Chambre c2;
	private Chambre c3;

	@BeforeEach
	void preparer() {
		alice = new Personne("Alice");
		c1 = new Chambre("1");
		c2 = new Chambre("2");
		c3 = new Chambre("3");
	}

	@Test
	@DisplayName("Le rang est la position dans les préférences (0 = préférée)")
	void rang() {
		alice.definirPreferences(List.of(c2, c3, c1));
		assertEquals(0, alice.rang(c2));
		assertEquals(1, alice.rang(c3));
		assertEquals(2, alice.rang(c1));
	}

	@Test
	@DisplayName("Une chambre absente des préférences a le rang -1")
	void rangChambreAbsente() {
		alice.definirPreferences(List.of(c1));
		assertEquals(-1, alice.rang(c3));
	}

	@Test
	@DisplayName("prefere compare strictement les rangs")
	void prefere() {
		alice.definirPreferences(List.of(c2, c3, c1));
		assertTrue(alice.prefere(c2, c1));
		assertFalse(alice.prefere(c1, c2));
		assertFalse(alice.prefere(c2, c2));
	}

	@Test
	@DisplayName("Redéfinir les préférences remplace les anciennes")
	void definirPreferencesRemplace() {
		alice.definirPreferences(List.of(c1, c2, c3));
		alice.definirPreferences(List.of(c3, c2, c1));
		assertEquals(List.of(c3, c2, c1), alice.getPreferencesOrdonnees());
	}

	@Test
	@DisplayName("Les préférences sont complètes quand elles contiennent n chambres")
	void preferencesCompletes() {
		assertFalse(alice.aPreferencesCompletes(3));
		alice.definirPreferences(List.of(c1, c2, c3));
		assertTrue(alice.aPreferencesCompletes(3));
		assertFalse(alice.aPreferencesCompletes(4));
	}

	@Test
	@DisplayName("La liste de préférences renvoyée n'est pas modifiable")
	void preferencesNonModifiables() {
		alice.definirPreferences(List.of(c1, c2, c3));
		assertThrows(UnsupportedOperationException.class,
				() -> alice.getPreferencesOrdonnees().add(c1));
	}

	@Test
	@DisplayName("Ajouter un ennemi le rend détectable")
	void ajouterEnnemi() {
		Personne bob = new Personne("Bob");
		assertFalse(alice.aPourEnnemi(bob));
		alice.ajouterEnnemi(bob);
		assertTrue(alice.aPourEnnemi(bob));
		assertEquals(1, alice.getEnnemis().size());
	}

	@Test
	@DisplayName("Ajouter deux fois le même ennemi ne crée pas de doublon")
	void ennemiSansDoublon() {
		Personne bob = new Personne("Bob");
		alice.ajouterEnnemi(bob);
		alice.ajouterEnnemi(bob);
		assertEquals(1, alice.getEnnemis().size());
	}

	@Test
	@DisplayName("Une personne ne peut pas être son propre ennemi")
	void autoEnnemiRefuse() {
		assertThrows(IllegalArgumentException.class, () -> alice.ajouterEnnemi(alice));
	}

	@Test
	@DisplayName("L'ensemble des ennemis renvoyé n'est pas modifiable")
	void ennemisNonModifiables() {
		Personne bob = new Personne("Bob");
		assertThrows(UnsupportedOperationException.class, () -> alice.getEnnemis().add(bob));
	}

	@Test
	@DisplayName("Deux personnes de même nom sont égales")
	void egaliteParNom() {
		assertEquals(new Personne("Alice"), alice);
		assertEquals(new Personne("Alice").hashCode(), alice.hashCode());
	}

	@Test
	@DisplayName("Un nom vide ou absent est refusé")
	void nomVideRefuse() {
		assertThrows(IllegalArgumentException.class, () -> new Personne(""));
		assertThrows(IllegalArgumentException.class, () -> new Personne(null));
	}
}