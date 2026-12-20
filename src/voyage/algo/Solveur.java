package voyage.algo;

import voyage.modele.Affectation;
import voyage.modele.Groupe;

/**
 * Algorithme de résolution : cherche une affectation des chambres qui minimise le nombre
 * de personnes jalouses.
 * <p>
 * Les différentes stratégies (algorithme du sujet, algorithme amélioré...) implémentent cette
 * interface, ce qui permet d'en changer sans modifier le reste du programme.
 */
public interface Solveur {

	/**
	 * Cherche une affectation de faible coût pour le groupe donné. Le groupe n'est pas modifié.
	 *
	 * @param groupe le groupe à résoudre
	 * @return l'affectation trouvée (chaque personne a une chambre, chaque chambre est utilisée une fois)
	 * @throws IllegalStateException si le groupe n'est pas prêt : vide, nombre de personnes différent
	 *         du nombre de chambres, ou préférences absentes ou incomplètes
	 */
	Affectation resoudre(Groupe groupe);
}