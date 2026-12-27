package voyage.algo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import voyage.modele.Affectation;
import voyage.modele.Chambre;
import voyage.modele.Groupe;
import voyage.modele.Personne;

/**
 * Algorithme de résolution amélioré, en deux phases.
 * <p>
 * <strong>Phase 1 : descente par « meilleur échange » avec redémarrages.</strong> Une descente part
 * d'une affectation et répète : tester <em>tous</em> les échanges possibles de deux personnes,
 * appliquer celui qui fait le plus baisser le coût, et s'arrêter quand plus aucun échange ne fait
 * baisser le coût. Le premier essai part de l'affectation naïve, les suivants d'affectations tirées
 * au hasard. La meilleure solution rencontrée donne un coût à battre.
 * <p>
 * <strong>Phase 2 : recherche exacte avec élagage</strong> (« branch and bound »). On attribue les
 * chambres personne par personne, en cherchant une affectation de coût <em>strictement</em> inférieur
 * à celui de la phase 1. Dès qu'on peut prouver qu'une affectation partielle ne pourra pas battre la
 * meilleure solution connue, on abandonne cette branche. Si la recherche va jusqu'au bout sans rien
 * trouver de mieux, la solution de la phase 1 est prouvée optimale. Un budget de nœuds explorés limite
 * le temps de calcul : s'il est épuisé, on garde la meilleure solution trouvée, sans preuve d'optimalité.
 * <p>
 * Le résultat n'est jamais moins bon que celui de la phase 1. Avec un {@link Random} initialisé par
 * une graine fixe, le résultat est reproductible. Une instance garde en mémoire les statistiques de
 * sa dernière résolution : elle ne doit pas être utilisée par plusieurs fils d'exécution à la fois.
 */
public class SolveurAmeliore implements Solveur {

	/** Nombre de descentes de la phase 1 (le premier essai plus les redémarrages aléatoires). */
	private final int nbEssais;

	/** Nombre maximal de nœuds explorés par la phase 2 (0 pour la supprimer). */
	private final long nbNoeudsMax;

	/** Générateur aléatoire utilisé pour les points de départ aléatoires. */
	private final Random hasard;

	/** Vrai si la dernière solution est prouvée optimale. */
	private boolean optimaleProuvee;

	/** Nombre de nœuds explorés par la phase 2 lors de la dernière résolution. */
	private long nbNoeudsExplores;

	/**
	 * Crée le solveur.
	 *
	 * @param nbEssais le nombre de descentes de la phase 1, au moins 1 (la première part de l'affectation naïve)
	 * @param nbNoeudsMax le budget de la phase 2, en nombre de nœuds explorés ; 0 pour ne faire que la phase 1
	 * @param hasard le générateur aléatoire (une graine fixe rend les résultats reproductibles)
	 * @throws IllegalArgumentException si nbEssais est inférieur à 1, si nbNoeudsMax est négatif
	 *         ou si hasard est absent
	 */
	public SolveurAmeliore(int nbEssais, long nbNoeudsMax, Random hasard) {
		if (nbEssais < 1)
			throw new IllegalArgumentException("Il faut au moins un essai.");
		if (nbNoeudsMax < 0)
			throw new IllegalArgumentException("Le budget de nœuds ne peut pas être négatif.");
		if (hasard == null)
			throw new IllegalArgumentException("Le générateur aléatoire est obligatoire.");
		this.nbEssais = nbEssais;
		this.nbNoeudsMax = nbNoeudsMax;
		this.hasard = hasard;
	}

	/**
	 * Indique si la solution de la dernière résolution est prouvée optimale : soit son coût est nul,
	 * soit la recherche exacte est allée jusqu'au bout sans trouver mieux.
	 *
	 * @return vrai si la dernière solution est optimale de façon certaine, faux sinon (ou si aucune
	 *         résolution n'a encore eu lieu)
	 */
	public boolean isOptimaleProuvee() {
		return optimaleProuvee;
	}

	/**
	 * @return le nombre de nœuds explorés par la phase 2 lors de la dernière résolution
	 */
	public long getNbNoeudsExplores() {
		return nbNoeudsExplores;
	}

	/**
	 * Résout le groupe : phase 1 puis phase 2.
	 *
	 * @param groupe le groupe à résoudre
	 * @return la meilleure affectation trouvée
	 * @throws IllegalStateException si le groupe n'est pas prêt (voir {@link Groupe#affectationNaive()})
	 */
	@Override
	public Affectation resoudre(Groupe groupe) {
		optimaleProuvee = false;
		nbNoeudsExplores = 0;

		Affectation meilleure = null;
		int meilleurCout = Integer.MAX_VALUE;
		for (int essai = 0; essai < nbEssais && meilleurCout > 0; essai++) {
			Affectation depart = (essai == 0) ? groupe.affectationNaive() : affectationAleatoire(groupe);
			Affectation fin = descendre(groupe, depart);
			int cout = groupe.cout(fin);
			if (cout < meilleurCout) {
				meilleure = fin;
				meilleurCout = cout;
			}
		}

		if (meilleurCout == 0) {
			optimaleProuvee = true;
			return meilleure;
		}

		RechercheExacte recherche = new RechercheExacte(groupe, nbNoeudsMax);
		Affectation mieux = recherche.chercherMieux(meilleurCout);
		nbNoeudsExplores = recherche.getNbNoeuds();
		if (mieux != null) {
			meilleure = mieux;
			meilleurCout = recherche.getMeilleurCout();
		}
		optimaleProuvee = !recherche.estInterrompue() || meilleurCout == 0;
		return meilleure;
	}

	// ------------------------------------------------------------------ phase 1

	/**
	 * Effectue une descente : applique le meilleur échange tant qu'il fait baisser le coût.
	 *
	 * @param groupe le groupe
	 * @param affectation l'affectation de départ, modifiée sur place
	 * @return la même affectation, une fois qu'aucun échange ne peut plus baisser le coût
	 */
	private Affectation descendre(Groupe groupe, Affectation affectation) {
		List<Personne> personnes = groupe.getPersonnes();
		int coutCourant = groupe.cout(affectation);

		while (coutCourant > 0) {
			int meilleurCout = coutCourant;
			Personne meilleurP = null;
			Personne meilleurQ = null;

			for (int i = 0; i < personnes.size(); i++) {
				for (int j = i + 1; j < personnes.size(); j++) {
					Personne p = personnes.get(i);
					Personne q = personnes.get(j);
					affectation.echanger(p, q);
					int cout = groupe.cout(affectation);
					affectation.echanger(p, q); // on annule le test
					if (cout < meilleurCout) {
						meilleurCout = cout;
						meilleurP = p;
						meilleurQ = q;
					}
				}
			}

			if (meilleurP == null)
				break; // aucun échange n'améliore : fin de la descente
			affectation.echanger(meilleurP, meilleurQ);
			coutCourant = meilleurCout;
		}
		return affectation;
	}

	/**
	 * @param groupe le groupe
	 * @return une affectation où les chambres sont distribuées au hasard
	 */
	private Affectation affectationAleatoire(Groupe groupe) {
		List<Chambre> chambres = new ArrayList<>(groupe.getChambres());
		Collections.shuffle(chambres, hasard);
		Affectation affectation = new Affectation();
		List<Personne> personnes = groupe.getPersonnes();
		for (int i = 0; i < personnes.size(); i++)
			affectation.affecter(personnes.get(i), chambres.get(i));
		return affectation;
	}

	// ------------------------------------------------------------------ phase 2

	/**
	 * Recherche exacte par séparation et évaluation (« branch and bound »).
	 * <p>
	 * Les personnes et les chambres sont repérées par leur numéro (leur position dans le groupe),
	 * ce qui permet d'utiliser des tableaux et d'explorer rapidement. Seules les personnes qui ont
	 * au moins un ennemi sont placées par la recherche : les autres ne sont jamais jalouses, et
	 * leur chambre n'intervient dans la jalousie de personne ; elles reçoivent à la fin les chambres
	 * restantes.
	 * <p>
	 * À chaque étape, on calcule une borne inférieure du coût final : le nombre de personnes qui
	 * seront jalouses quelle que soit la suite. Si cette borne atteint déjà la meilleure solution
	 * connue, la branche est abandonnée.
	 */
	private static final class RechercheExacte {

		/** Les personnes du groupe, dans l'ordre du groupe. */
		private final List<Personne> personnes;

		/** Les chambres du groupe, dans l'ordre du groupe. */
		private final List<Chambre> chambres;

		/** Nombre de personnes (égal au nombre de chambres). */
		private final int n;

		/** rang[p][r] : position de la chambre r dans les préférences de la personne p (0 = préférée). */
		private final int[][] rang;

		/** preferees[p] : numéros des chambres de la personne p, de la préférée à la moins préférée. */
		private final int[][] preferees;

		/** ennemis[p] : numéros des personnes que p n'aime pas. */
		private final int[][] ennemis;

		/** Numéros des personnes qui ont au moins un ennemi, les plus contraintes d'abord. */
		private final int[] ordre;

		/** Budget de nœuds explorés. */
		private final long limite;

		/** chambreDe[p] : numéro de la chambre de p dans l'affectation en construction, ou -1. */
		private final int[] chambreDe;

		/** prise[r] : vrai si la chambre r est déjà attribuée dans l'affectation en construction. */
		private final boolean[] prise;

		/** Nombre de nœuds explorés. */
		private long noeuds;

		/** Vrai si la recherche a été arrêtée parce que le budget est épuisé. */
		private boolean interrompue;

		/** Coût de la meilleure solution connue (la borne à battre au départ). */
		private int meilleurCout;

		/** Meilleure affectation trouvée par cette recherche (chambreDe de ses personnes), ou null. */
		private int[] meilleureSolution;

		/**
		 * Prépare la recherche pour un groupe prêt à être résolu.
		 *
		 * @param groupe le groupe
		 * @param limite le budget de nœuds explorés
		 */
		RechercheExacte(Groupe groupe, long limite) {
			this.personnes = groupe.getPersonnes();
			this.chambres = groupe.getChambres();
			this.n = personnes.size();
			this.limite = limite;
			this.rang = new int[n][n];
			this.preferees = new int[n][];
			this.ennemis = new int[n][];
			for (int p = 0; p < n; p++) {
				Personne personne = personnes.get(p);
				for (int r = 0; r < n; r++)
					rang[p][r] = personne.rang(chambres.get(r));
				preferees[p] = new int[n];
				for (int r = 0; r < n; r++)
					preferees[p][rang[p][r]] = r;
				List<Integer> voisins = new ArrayList<>();
				for (int q = 0; q < n; q++) {
					if (personne.aPourEnnemi(personnes.get(q)))
						voisins.add(q);
				}
				ennemis[p] = voisins.stream().mapToInt(Integer::intValue).toArray();
			}
			List<Integer> actives = new ArrayList<>();
			for (int p = 0; p < n; p++) {
				if (ennemis[p].length > 0)
					actives.add(p);
			}
			actives.sort((a, b) -> ennemis[b].length != ennemis[a].length
					? Integer.compare(ennemis[b].length, ennemis[a].length)
					: Integer.compare(a, b));
			this.ordre = actives.stream().mapToInt(Integer::intValue).toArray();
			this.chambreDe = new int[n];
			Arrays.fill(chambreDe, -1);
			this.prise = new boolean[n];
		}

		/**
		 * Cherche une affectation de coût strictement inférieur à la borne donnée.
		 *
		 * @param borne le coût à battre
		 * @return la meilleure affectation trouvée, ou null si aucune ne bat la borne
		 *         (soit parce qu'il n'y en a pas, soit parce que le budget est épuisé)
		 */
		Affectation chercherMieux(int borne) {
			meilleurCout = borne;
			meilleureSolution = null;
			explorer(0);
			return meilleureSolution == null ? null : construireAffectation(meilleureSolution);
		}

		/** @return le nombre de nœuds explorés */
		long getNbNoeuds() {
			return noeuds;
		}

		/** @return vrai si la recherche a été interrompue par l'épuisement du budget */
		boolean estInterrompue() {
			return interrompue;
		}

		/** @return le coût de la meilleure solution connue */
		int getMeilleurCout() {
			return meilleurCout;
		}

		/**
		 * Explore les affectations de la personne numéro {@code indice} (dans {@link #ordre}) et des suivantes.
		 *
		 * @param indice la position, dans {@link #ordre}, de la personne à placer
		 */
		private void explorer(int indice) {
			if (noeuds >= limite) {
				interrompue = true;
				return;
			}
			noeuds++;

			int minimum = borneInferieure();
			if (minimum >= meilleurCout)
				return; // cette branche ne peut pas battre la meilleure solution connue
			if (indice == ordre.length) {
				meilleurCout = minimum; // toutes les personnes concernées sont placées : le coût est exact
				meilleureSolution = chambreDe.clone();
				return;
			}

			int p = ordre[indice];
			for (int r : preferees[p]) { // la chambre préférée d'abord, pour trouver vite de bonnes solutions
				if (prise[r])
					continue;
				prise[r] = true;
				chambreDe[p] = r;
				explorer(indice + 1);
				chambreDe[p] = -1;
				prise[r] = false;
				if (interrompue || meilleurCout == 0)
					return;
			}
		}

		/**
		 * Calcule une borne inférieure du coût de toute affectation qui complète l'affectation partielle :
		 * le nombre de personnes qui seront jalouses quelle que soit la suite.
		 * <ul>
		 * <li>une personne placée est jalouse si un ennemi déjà placé a une chambre qu'elle préfère ;</li>
		 * <li>une personne placée, dont des ennemis ne sont pas encore placés, sera jalouse s'il reste moins
		 * de chambres libres moins bien classées que la sienne que d'ennemis à placer ;</li>
		 * <li>une personne non placée, dont un ennemi est placé, sera jalouse s'il ne reste aucune chambre
		 * libre mieux classée que la meilleure des chambres de ses ennemis placés.</li>
		 * </ul>
		 *
		 * @return la borne inférieure du coût
		 */
		private int borneInferieure() {
			int compte = 0;
			for (int p : ordre) {
				int chambre = chambreDe[p];
				if (chambre >= 0) {
					int monRang = rang[p][chambre];
					int nonPlaces = 0;
					boolean jaloux = false;
					for (int q : ennemis[p]) {
						int chambreQ = chambreDe[q];
						if (chambreQ < 0)
							nonPlaces++;
						else if (rang[p][chambreQ] < monRang) {
							jaloux = true;
							break;
						}
					}
					if (jaloux) {
						compte++;
					} else if (nonPlaces > 0) {
						int moinsBonnes = 0;
						for (int r = 0; r < n; r++) {
							if (!prise[r] && rang[p][r] > monRang)
								moinsBonnes++;
						}
						if (moinsBonnes < nonPlaces)
							compte++;
					}
				} else {
					int meilleurRangEnnemi = n;
					for (int q : ennemis[p]) {
						int chambreQ = chambreDe[q];
						if (chambreQ >= 0 && rang[p][chambreQ] < meilleurRangEnnemi)
							meilleurRangEnnemi = rang[p][chambreQ];
					}
					if (meilleurRangEnnemi < n) {
						boolean possible = false;
						for (int r = 0; r < n && !possible; r++) {
							if (!prise[r] && rang[p][r] < meilleurRangEnnemi)
								possible = true;
						}
						if (!possible)
							compte++;
					}
				}
			}
			return compte;
		}

		/**
		 * Transforme une solution de la recherche en affectation complète : les personnes sans ennemi
		 * reçoivent les chambres restantes, dans l'ordre du groupe.
		 *
		 * @param solution le numéro de chambre de chaque personne, ou -1 si elle n'a pas été placée
		 * @return l'affectation complète
		 */
		private Affectation construireAffectation(int[] solution) {
			boolean[] utilisee = new boolean[n];
			for (int p : ordre)
				utilisee[solution[p]] = true;
			int prochaine = 0;
			Affectation affectation = new Affectation();
			for (int p = 0; p < n; p++) {
				int chambre = solution[p];
				if (chambre < 0) {
					while (utilisee[prochaine])
						prochaine++;
					chambre = prochaine;
					utilisee[prochaine] = true;
				}
				affectation.affecter(personnes.get(p), chambres.get(chambre));
			}
			return affectation;
		}
	}
}