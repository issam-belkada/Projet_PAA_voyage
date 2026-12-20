package voyage.algo;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import voyage.modele.Affectation;
import voyage.modele.Groupe;
import voyage.modele.Personne;

/**
 * Algorithme approximatif donné dans le sujet (algorithme 1).
 * <p>
 * On part de l'affectation naïve, puis on répète k fois : choisir au hasard une personne p,
 * choisir au hasard l'une des personnes qu'elle n'aime pas (son voisin dans le graphe), échanger
 * leurs chambres, et garder l'échange seulement s'il fait <em>strictement</em> baisser le coût.
 * <p>
 * Précisions d'interprétation :
 * <ul>
 * <li>le « voisin » de p est une personne que p n'aime pas, puisque le groupe est un graphe de
 * relations « ne s'aiment pas » ;</li>
 * <li>si la personne tirée n'a aucun voisin, l'essai est simplement perdu ;</li>
 * <li>au lieu de copier l'affectation, l'échange est appliqué puis annulé s'il n'améliore pas,
 * ce qui donne le même résultat à moindre coût.</li>
 * </ul>
 * L'algorithme ne garantit pas de trouver l'optimum. Avec un {@link Random} initialisé par une
 * graine fixe, le résultat est reproductible.
 */
public class SolveurNaif implements Solveur {

	/** Nombre d'essais d'échange (le paramètre k du sujet). */
	private final int nbEssais;

	/** Générateur aléatoire utilisé pour choisir les personnes. */
	private final Random hasard;

	/**
	 * Crée le solveur.
	 *
	 * @param nbEssais le nombre d'essais d'échange (0 ou plus)
	 * @param hasard le générateur aléatoire (une graine fixe rend les résultats reproductibles)
	 * @throws IllegalArgumentException si nbEssais est négatif ou si hasard est absent
	 */
	public SolveurNaif(int nbEssais, Random hasard) {
		if (nbEssais < 0)
			throw new IllegalArgumentException("Le nombre d'essais ne peut pas être négatif.");
		if (hasard == null)
			throw new IllegalArgumentException("Le générateur aléatoire est obligatoire.");
		this.nbEssais = nbEssais;
		this.hasard = hasard;
	}

	/**
	 * Résout le groupe par l'algorithme du sujet.
	 *
	 * @param groupe le groupe à résoudre
	 * @return une affectation dont le coût n'est jamais supérieur à celui de l'affectation naïve
	 * @throws IllegalStateException si le groupe n'est pas prêt (voir {@link Groupe#affectationNaive()})
	 */
	@Override
	public Affectation resoudre(Groupe groupe) {
		Affectation courante = groupe.affectationNaive();
		int coutCourant = groupe.cout(courante);
		List<Personne> personnes = groupe.getPersonnes();

		for (int essai = 0; essai < nbEssais; essai++) {
			Personne p = personnes.get(hasard.nextInt(personnes.size()));
			List<Personne> voisins = voisinsDe(p, personnes);
			if (voisins.isEmpty())
				continue;
			Personne q = voisins.get(hasard.nextInt(voisins.size()));

			courante.echanger(p, q);
			int nouveauCout = groupe.cout(courante);
			if (nouveauCout < coutCourant)
				coutCourant = nouveauCout;
			else
				courante.echanger(p, q); // pas d'amélioration : on annule l'échange
		}
		return courante;
	}

	/**
	 * @param p la personne
	 * @param personnes toutes les personnes du groupe, dans l'ordre du groupe
	 * @return les personnes que p n'aime pas, dans l'ordre du groupe (ordre stable, résultats reproductibles)
	 */
	private List<Personne> voisinsDe(Personne p, List<Personne> personnes) {
		List<Personne> voisins = new ArrayList<>();
		for (Personne q : personnes) {
			if (p.aPourEnnemi(q))
				voisins.add(q);
		}
		return voisins;
	}
}