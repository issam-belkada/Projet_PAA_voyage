package voyage.appli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import voyage.modele.Groupe;

/**
 * Tests de {@link ConstructeurGroupe} : construction d'un groupe à la main.
 */
class ConstructeurGroupeTest {

    private ConstructeurGroupe brouillon;

    @BeforeEach
    void preparer() {
        brouillon = new ConstructeurGroupe();
        brouillon.ajouterPersonne("Issam");
        brouillon.ajouterChambre("B33");
        brouillon.ajouterPersonne(" Walid ");
        brouillon.ajouterChambre("B30");
    }

    private void classer(String personne, String... chambres) {
        for (String chambre : chambres) {
            brouillon.ajouterPreference(personne, chambre);
        }
    }

    @Test
    @DisplayName("Le groupe construit contient tout, et la session trouve la solution")
    void construireEtResoudre() {
        brouillon.ajouterRelation("Issam", "Walid");
        classer("Issam", "B33", "B30");
        classer("Walid", "B30", "B33");
        Groupe groupe = brouillon.construire();
        assertEquals(2, groupe.getNbPersonnes());
        assertTrue(groupe.getPersonne("Walid").aPourEnnemi(groupe.getPersonne("Issam")));
        assertEquals("B30", groupe.getPersonne("Walid").getPreferencesOrdonnees().get(0).getNom());

        Session session = Session.depuisGroupe(groupe);
        session.resoudre();
        assertEquals(0, session.getCout());
    }

    @Test
    @DisplayName("Sans toutes les préférences, le groupe ne peut pas être construit")
    void preferencesObligatoires() {
        assertTrue(brouillon.getPreferences("Issam").isEmpty());
        classer("Issam", "B30", "B33");
        classer("Walid", "B33");
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> brouillon.construire());
        assertTrue(e.getMessage().endsWith("pour : Walid."));
        assertEquals(List.of("B30"), brouillon.getChambresAClasser("Walid"));

        classer("Walid", "B30");
        assertTrue(brouillon.getPersonnesACompleter().isEmpty());
        assertEquals(2, brouillon.construire().getNbPersonnes());
    }

    @Test
    @DisplayName("Une chambre ajoutée ou supprimée met à jour ce qu'il reste à classer")
    void chambresModifiees() {
        classer("Issam", "B30", "B33");
        brouillon.ajouterChambre("B35");
        assertEquals(List.of("B35"), brouillon.getChambresAClasser("Issam"));
        brouillon.supprimerChambre("B30");
        assertEquals(List.of("B33"), brouillon.getPreferences("Issam"));
        brouillon.supprimerPreference("Issam", "B33");
        assertTrue(brouillon.getPreferences("Issam").isEmpty());
    }

    @Test
    @DisplayName("Préférences sans personne, sans chambre, inconnues ou en double sont refusées")
    void preferencesRefusees() {
        classer("Issam", "B33");
        assertThrows(IllegalArgumentException.class, () -> brouillon.ajouterPreference("Issam", "B33"));
        assertThrows(IllegalArgumentException.class, () -> brouillon.ajouterPreference("Issam", "B99"));
        assertThrows(IllegalArgumentException.class, () -> brouillon.ajouterPreference("Issam", null));
        assertThrows(IllegalArgumentException.class, () -> brouillon.ajouterPreference(null, "B33"));
    }

    @Test
    @DisplayName("Un déplacement s'arrête aux extrémités du classement")
    void deplacement() {
        classer("Issam", "B33", "B30");
        assertEquals(0, brouillon.deplacerChambre("Issam", 0, -1));
        assertEquals(1, brouillon.deplacerChambre("Issam", 0, 1));
        assertEquals(List.of("B30", "B33"), brouillon.getPreferences("Issam"));
        assertThrows(IllegalArgumentException.class, () -> brouillon.deplacerChambre("Issam", -1, 1));
    }

    @Test
    @DisplayName("Noms vides, invalides ou en double sont refusés")
    void nomsRefuses() {
        for (String nom : new String[] {null, " ", "a b", "x-y", "a,b", "Issam"}) {
            assertThrows(IllegalArgumentException.class, () -> brouillon.ajouterPersonne(nom));
        }
        assertThrows(IllegalArgumentException.class, () -> brouillon.ajouterChambre("B33"));
    }

    @Test
    @DisplayName("Relations avec soi-même, inconnues ou en double sont refusées")
    void relationsRefusees() {
        brouillon.ajouterRelation("Issam", "Walid");
        assertThrows(IllegalArgumentException.class, () -> brouillon.ajouterRelation("Walid", "Issam"));
        assertThrows(IllegalArgumentException.class, () -> brouillon.ajouterRelation("Issam", "Issam"));
        assertThrows(IllegalArgumentException.class, () -> brouillon.ajouterRelation("Issam", "Joe"));
        assertThrows(IllegalArgumentException.class, () -> brouillon.ajouterRelation("Issam", null));
    }

    @Test
    @DisplayName("Supprimer une personne supprime ses relations")
    void suppressionPersonne() {
        brouillon.ajouterRelation("Issam", "Walid");
        brouillon.supprimerPersonne("Walid");
        assertEquals(List.of("Issam"), brouillon.getPersonnes());
        assertTrue(brouillon.getRelations().isEmpty());
    }

    @Test
    @DisplayName("Un groupe vide ou déséquilibré ne peut pas être construit")
    void groupeIncomplet() {
        brouillon.ajouterPersonne("Joe");
        assertThrows(IllegalStateException.class, () -> brouillon.construire());
        brouillon.vider();
        assertThrows(IllegalStateException.class, () -> brouillon.construire());
    }
}