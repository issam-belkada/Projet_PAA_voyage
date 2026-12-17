package voyage.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests de la classe {@link Chambre}.
 */
class ChambreTest {

	@Test
	@DisplayName("Le nom et l'affichage d'une chambre sont son nom")
	void nomEtAffichage() {
		Chambre c = new Chambre("salon1");
		assertEquals("salon1", c.getNom());
		assertEquals("salon1", c.toString());
	}

	@Test
	@DisplayName("Deux chambres de même nom sont égales et ont le même hashCode")
	void egaliteParNom() {
		Chambre a = new Chambre("cave");
		Chambre b = new Chambre("cave");
		assertEquals(a, b);
		assertEquals(a.hashCode(), b.hashCode());
	}

	@Test
	@DisplayName("Deux chambres de noms différents ne sont pas égales")
	void inegaliteParNom() {
		assertNotEquals(new Chambre("cave"), new Chambre("salon"));
	}

	@Test
	@DisplayName("Un nom vide ou absent est refusé")
	void nomVideRefuse() {
		assertThrows(IllegalArgumentException.class, () -> new Chambre(""));
		assertThrows(IllegalArgumentException.class, () -> new Chambre("   "));
		assertThrows(IllegalArgumentException.class, () -> new Chambre(null));
	}
}