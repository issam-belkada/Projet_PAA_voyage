package voyage.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests de la classe {@link Affectation}.
 */
class AffectationTest {

	private Personne a;
	private Personne b;
	private Chambre c1;
	private Chambre c2;
	private Affectation aff;

	@BeforeEach
	void preparer() {
		a = new Personne("A");
		b = new Personne("B");
		c1 = new Chambre("1");
		c2 = new Chambre("2");
		aff = new Affectation();
		aff.affecter(a, c1);
		aff.affecter(b, c2);
	}

	@Test
	@DisplayName("Chaque personne retrouve sa chambre")
	void getChambre() {
		assertEquals(c1, aff.getChambre(a));
		assertEquals(c2, aff.getChambre(b));
		assertNull(aff.getChambre(new Personne("Z")));
		assertEquals(2, aff.taille());
	}

	@Test
	@DisplayName("Une chambre déjà attribuée à quelqu'un d'autre est refusée")
	void chambreDejaPrise() {
		Personne c = new Personne("C");
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> aff.affecter(c, c1));
		assertTrue(e.getMessage().contains("déjà attribuée"));
	}

	@Test
	@DisplayName("Réaffecter la même chambre à la même personne est autorisé")
	void memeChambreMemePersonne() {
		aff.affecter(a, c1);
		assertEquals(c1, aff.getChambre(a));
	}

	@Test
	@DisplayName("Des arguments absents sont refusés")
	void argumentsAbsents() {
		assertThrows(IllegalArgumentException.class, () -> aff.affecter(null, c1));
		assertThrows(IllegalArgumentException.class, () -> aff.affecter(a, null));
	}

	@Test
	@DisplayName("estLibre distingue les chambres prises des chambres libres")
	void estLibre() {
		assertFalse(aff.estLibre(c1));
		assertTrue(aff.estLibre(new Chambre("3")));
	}

	@Test
	@DisplayName("L'échange permute les chambres de deux personnes")
	void echanger() {
		aff.echanger(a, b);
		assertEquals(c2, aff.getChambre(a));
		assertEquals(c1, aff.getChambre(b));
	}

	@Test
	@DisplayName("Échanger deux fois rétablit l'affectation d'origine")
	void echangerDeuxFois() {
		Affectation avant = aff.copier();
		aff.echanger(a, b);
		aff.echanger(a, b);
		assertEquals(avant, aff);
	}

	@Test
	@DisplayName("Échanger avec une personne sans chambre est refusé")
	void echangerSansChambre() {
		assertThrows(IllegalArgumentException.class, () -> aff.echanger(a, new Personne("Z")));
	}

	@Test
	@DisplayName("Modifier la copie ne modifie pas l'original")
	void copieIndependante() {
		Affectation copie = aff.copier();
		assertEquals(aff, copie);
		copie.echanger(a, b);
		assertNotEquals(aff, copie);
		assertEquals(c1, aff.getChambre(a));
	}

	@Test
	@DisplayName("L'attribution renvoyée n'est pas modifiable")
	void attributionNonModifiable() {
		assertThrows(UnsupportedOperationException.class, () -> aff.getAttribution().clear());
	}

	@Test
	@DisplayName("L'affichage donne une ligne personne:chambre dans l'ordre d'ajout")
	void affichage() {
		assertEquals("A:1\nB:2\n", aff.toString());
		aff.echanger(a, b);
		assertEquals("A:2\nB:1\n", aff.toString());
	}
}