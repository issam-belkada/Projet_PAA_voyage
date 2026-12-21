package voyage.algo;

import java.util.List;

import voyage.modele.Affectation;
import voyage.modele.Chambre;
import voyage.modele.Groupe;
import voyage.modele.Personne;

/**
 * Référence exacte pour les tests : essaie toutes les affectations possibles.
 * Réservée aux petits groupes (au plus 9 personnes : n! affectations).
 */
final class ForceBrute {

	private ForceBrute() {
	}

	/**
	 * @param groupe un petit groupe prêt à être résolu
	 * @return le coût minimal que peut atteindre une affectation de ce groupe
	 */
	static int coutMinimal(Groupe groupe) {
		List<Personne> personnes = groupe.getPersonnes();
		List<Chambre> chambres = groupe.getChambres();
		int[] ordre = new int[chambres.size()];
		for (int i = 0; i < ordre.length; i++)
			ordre[i] = i;
		int[] meilleur = { Integer.MAX_VALUE };
		permuter(groupe, personnes, chambres, ordre, 0, meilleur);
		return meilleur[0];
	}

	/** Génère toutes les permutations des chambres : la personne i reçoit la chambre ordre[i]. */
	private static void permuter(Groupe groupe, List<Personne> personnes, List<Chambre> chambres, int[] ordre,
			int debut, int[] meilleur) {
		if (debut == ordre.length) {
			Affectation affectation = new Affectation();
			for (int i = 0; i < ordre.length; i++)
				affectation.affecter(personnes.get(i), chambres.get(ordre[i]));
			meilleur[0] = Math.min(meilleur[0], groupe.cout(affectation));
			return;
		}
		for (int i = debut; i < ordre.length; i++) {
			echangerCases(ordre, debut, i);
			permuter(groupe, personnes, chambres, ordre, debut + 1, meilleur);
			echangerCases(ordre, debut, i);
		}
	}

	private static void echangerCases(int[] t, int i, int j) {
		int tmp = t[i];
		t[i] = t[j];
		t[j] = tmp;
	}
}