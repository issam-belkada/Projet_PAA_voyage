package voyage.appli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import voyage.algo.Solveur;
import voyage.modele.Affectation;
import voyage.modele.Groupe;

class SessionTest {

    @TempDir
    Path dossierTemp;

    private Groupe groupeFigure1;
    private Path fichierGroupeTemp;

    @BeforeEach
    void preparerDonnees() throws IOException {
        groupeFigure1 = creerGroupeFigure1();

        String contenu = String.join(System.lineSeparator(),
                "personne(A).",
                "personne(B).",
                "personne(C).",
                "personne(D).",
                "chambre(1).",
                "chambre(2).",
                "chambre(3).",
                "chambre(4).",
                "deteste(A,B).",
                "deteste(B,C).",
                "deteste(B,D).",
                "preferences(A,1,2,3,4).",
                "preferences(B,1,3,2,4).",
                "preferences(C,3,2,1,4).",
                "preferences(D,1,4,2,3)."
        ) + System.lineSeparator();

        fichierGroupeTemp = dossierTemp.resolve("groupe_fig1.txt");
        Files.writeString(fichierGroupeTemp, contenu, StandardCharsets.UTF_8);
    }

    private static String formaterAffectationLigne(Affectation aff) {
        return aff.toString().replaceAll("\\R+", ", ").replaceAll(", $", "").trim();
    }

    @Test
    @DisplayName("Chargement depuis fichier initialise l'affectation naive et le cout")
    void chargementDepuisFichier() throws Exception {
        Session session = Session.depuisFichier(fichierGroupeTemp.toString());

        assertNotNull(session.getAffectation());
        assertEquals("A:1, B:3, C:2, D:4", formaterAffectationLigne(session.getAffectation()));
        assertEquals(2, session.getCout());
        assertEquals(2, session.getJaloux().size());
    }

    @Test
    @DisplayName("Echange de deux personnes met a jour l'affectation et le cout")
    void echangeMetAJourAffectationEtCout() {
        Solveur solveurIdentite = groupe -> groupe.affectationNaive();
        Session session = new Session(groupeFigure1, solveurIdentite, null);

        assertEquals(2, session.getCout());
        session.echanger("B", "C");

        Affectation aff = session.getAffectation();
        assertEquals("1", aff.getChambre(groupeFigure1.getPersonne("A")).getNom());
        assertEquals("2", aff.getChambre(groupeFigure1.getPersonne("B")).getNom());
        assertEquals("3", aff.getChambre(groupeFigure1.getPersonne("C")).getNom());
        assertEquals("4", aff.getChambre(groupeFigure1.getPersonne("D")).getNom());
        assertEquals(1, session.getCout());
    }

    @Test
    @DisplayName("Echange avec une personne inconnue leve IllegalArgumentException")
    void echangePersonneInconnue() {
        Solveur solveurIdentite = groupe -> groupe.affectationNaive();
        Session session = new Session(groupeFigure1, solveurIdentite, null);
        String avant = formaterAffectationLigne(session.getAffectation());

        assertThrows(IllegalArgumentException.class, () -> session.echanger("A", "INCONNU"));
        assertEquals(avant, formaterAffectationLigne(session.getAffectation()));
    }

    @Test
    @DisplayName("Resolution remplace l'affectation courante par celle du solveur")
    void resolutionRemplaceAffectation() {
        Solveur solveurOptimum = groupe -> {
            Affectation meilleure = new Affectation();
            meilleure.affecter(groupe.getPersonne("A"), groupe.getChambre("1"));
            meilleure.affecter(groupe.getPersonne("B"), groupe.getChambre("2"));
            meilleure.affecter(groupe.getPersonne("C"), groupe.getChambre("3"));
            meilleure.affecter(groupe.getPersonne("D"), groupe.getChambre("4"));
            return meilleure;
        };

        Session session = new Session(groupeFigure1, solveurOptimum, null);
        assertEquals(2, session.getCout());

        session.resoudre();

        assertEquals("A:1, B:2, C:3, D:4", formaterAffectationLigne(session.getAffectation()));
        assertEquals(1, session.getCout());
    }

    @Test
    @DisplayName("Sauvegarde ecrit le groupe, l'affectation et le cout dans un fichier distinct")
    void sauvegardeEcritFichierValide() throws Exception {
        Session session = Session.depuisFichier(fichierGroupeTemp.toString());
        session.echanger("B", "C");

        Path sortie = dossierTemp.resolve("solution_fig1.txt");
        session.sauvegarder(sortie.toString());

        assertTrue(Files.exists(sortie));
        String contenu = Files.readString(sortie, StandardCharsets.UTF_8);
        assertTrue(contenu.contains("affectation(A,1)."));
        assertTrue(contenu.contains("affectation(B,2)."));
        assertTrue(contenu.contains("affectation(C,3)."));
        assertTrue(contenu.contains("affectation(D,4)."));
        assertTrue(contenu.contains("cout(1)."));
    }

    @Test
    @DisplayName("Sauvegarde refuse d'ecraser le fichier du groupe d'origine")
    void refuseEcraserFichierOrigine() throws Exception {
        String contenuAvant = Files.readString(fichierGroupeTemp, StandardCharsets.UTF_8);
        Session session = Session.depuisFichier(fichierGroupeTemp.toString());

        IOException ex = assertThrows(IOException.class,
                () -> session.sauvegarder(fichierGroupeTemp.toString()));

        assertTrue(ex.getMessage().toLowerCase().contains("origine")
                || ex.getMessage().toLowerCase().contains("écraser")
                || ex.getMessage().toLowerCase().contains("ecraser"));
        assertEquals(contenuAvant, Files.readString(fichierGroupeTemp, StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Sauvegarde refuse un chemin vide ou blanc")
    void refuseCheminVide() throws Exception {
        Session session = Session.depuisFichier(fichierGroupeTemp.toString());

        assertThrows(IllegalArgumentException.class, () -> session.sauvegarder("   "));
        assertFalse(Files.exists(dossierTemp.resolve("   ")));
    }

    @Test
    @DisplayName("Mode manuel sans fichier d'origine autorise n'importe quel chemin de sauvegarde")
    void modeManuelAutoriseSauvegarde() throws Exception {
        Solveur solveurIdentite = groupe -> groupe.affectationNaive();
        Session session = new Session(groupeFigure1, solveurIdentite, null);

        Path sortie = dossierTemp.resolve("export_manuel.txt");
        session.sauvegarder(sortie.toString());

        assertTrue(Files.exists(sortie));
        assertNotEquals("", Files.readString(sortie, StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Sauvegarde refuse d'ecraser le fichier d'origine via un chemin relatif equivalent")
    void refuseEcraserFichierOrigineViaCheminRelatif() throws Exception {
        String contenuAvant = Files.readString(fichierGroupeTemp, StandardCharsets.UTF_8);
        Session session = Session.depuisFichier(fichierGroupeTemp.toString());

        Path dossierParent = fichierGroupeTemp.getParent();
        Path cheminEquivalent = dossierParent
                .resolve("sous_dossier")
                .resolve("..")
                .resolve(fichierGroupeTemp.getFileName());

        IOException ex = assertThrows(IOException.class,
                () -> session.sauvegarder(cheminEquivalent.toString()));

        assertTrue(ex.getMessage().toLowerCase().contains("origine")
                || ex.getMessage().toLowerCase().contains("écraser")
                || ex.getMessage().toLowerCase().contains("ecraser"));
        assertEquals(contenuAvant, Files.readString(fichierGroupeTemp, StandardCharsets.UTF_8));
    }

    private Groupe creerGroupeFigure1() {
        Groupe g = new Groupe();
        for (String nom : List.of("A", "B", "C", "D")) {
            g.ajouterPersonne(nom);
        }
        for (String num : List.of("1", "2", "3", "4")) {
            g.ajouterChambre(num);
        }
        g.ajouterRelation("A", "B");
        g.ajouterRelation("B", "C");
        g.ajouterRelation("B", "D");

        g.definirPreferences("A", List.of("1", "2", "3", "4"));
        g.definirPreferences("B", List.of("1", "3", "2", "4"));
        g.definirPreferences("C", List.of("3", "2", "1", "4"));
        g.definirPreferences("D", List.of("1", "4", "2", "3"));
        return g;
    }
}