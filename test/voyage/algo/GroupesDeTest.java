package voyage.algo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import voyage.modele.Groupe;

/**
 * Fabrique de groupes pour les tests des algorithmes.
 */
public final class GroupesDeTest {

	public static final String FIGURE1_FICHIER = String.join("\n",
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
	) + "\n";
	
	private GroupesDeTest() {
	}

	/**
	 * @return le groupe de la Figure 1 du sujet : A, B, C, D ; B n'aime personne.
	 *         Le coût minimal de ce groupe est 1.
	 */
	static Groupe figure1() {
		Groupe g = new Groupe();
		for (String nom : List.of("A", "B", "C", "D"))
			g.ajouterPersonne(nom);
		for (String nom : List.of("1", "2", "3", "4"))
			g.ajouterChambre(nom);
		g.ajouterRelation("B", "A");
		g.ajouterRelation("B", "C");
		g.ajouterRelation("B", "D");
		g.definirPreferences("A", List.of("1", "2", "3", "4"));
		g.definirPreferences("B", List.of("1", "3", "2", "4"));
		g.definirPreferences("C", List.of("3", "2", "1", "4"));
		g.definirPreferences("D", List.of("1", "4", "2", "3"));
		return g;
	}

	/**
	 * Fabrique un groupe aléatoire reproductible.
	 *
	 * @param n nombre de personnes et de chambres
	 * @param densite probabilité qu'une relation « ne s'aiment pas » existe entre deux personnes
	 * @param graine graine du générateur aléatoire
	 * @return le groupe, prêt à être résolu
	 */
	static Groupe aleatoire(int n, double densite, long graine) {
		Random hasard = new Random(graine);
		Groupe g = new Groupe();
		for (int i = 0; i < n; i++) {
			g.ajouterPersonne("p" + i);
			g.ajouterChambre("c" + i);
		}
		for (int i = 0; i < n; i++) {
			for (int j = i + 1; j < n; j++) {
				if (hasard.nextDouble() < densite)
					g.ajouterRelation("p" + i, "p" + j);
			}
		}
		for (int i = 0; i < n; i++) {
			List<String> chambres = new ArrayList<>();
			for (int k = 0; k < n; k++)
				chambres.add("c" + k);
			Collections.shuffle(chambres, hasard);
			g.definirPreferences("p" + i, chambres);
		}
		return g;
	}
}