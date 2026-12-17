package voyage.modele;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Représente une solution du problème : l'association de chaque personne à une chambre.
 * <p>
 * Cette classe ne connaît ni les préférences ni les relations : c'est une donnée pure,
 * facile à copier et à comparer. Le coût d'une affectation est calculé par {@link Groupe}.
 * Une chambre ne peut être attribuée qu'à une seule personne à la fois.
 */
public class Affectation {

	/** Chambre attribuée à chaque personne, dans l'ordre d'insertion. */
	private final Map<Personne, Chambre> attribution;

	/**
	 * Crée une affectation vide.
	 */
	public Affectation() {
		this.attribution = new LinkedHashMap<>();
	}

	/**
	 * Attribue une chambre à une personne. Si la personne avait déjà une chambre, elle est remplacée.
	 *
	 * @param p la personne
	 * @param c la chambre
	 * @throws IllegalArgumentException si un argument est absent ou si la chambre est déjà
	 *         attribuée à une autre personne
	 */
	public void affecter(Personne p, Chambre c) {
		if (p == null || c == null)
			throw new IllegalArgumentException("La personne et la chambre sont obligatoires.");
		for (Map.Entry<Personne, Chambre> e : attribution.entrySet()) {
			if (e.getValue().equals(c) && !e.getKey().equals(p))
				throw new IllegalArgumentException(
						"La chambre " + c + " est déjà attribuée à " + e.getKey() + ".");
		}
		attribution.put(p, c);
	}

	/**
	 * @param p la personne
	 * @return la chambre de la personne, ou null si elle n'en a pas
	 */
	public Chambre getChambre(Personne p) {
		return attribution.get(p);
	}

	/**
	 * @param c la chambre
	 * @return vrai si personne n'occupe cette chambre
	 */
	public boolean estLibre(Chambre c) {
		return !attribution.containsValue(c);
	}

	/**
	 * Échange les chambres de deux personnes.
	 *
	 * @param p la première personne
	 * @param q la seconde personne
	 * @throws IllegalArgumentException si l'une des deux n'a pas de chambre
	 */
	public void echanger(Personne p, Personne q) {
		Chambre chambreP = attribution.get(p);
		Chambre chambreQ = attribution.get(q);
		if (chambreP == null || chambreQ == null)
			throw new IllegalArgumentException("Les deux personnes doivent avoir une chambre.");
		attribution.put(p, chambreQ);
		attribution.put(q, chambreP);
	}

	/**
	 * @return le nombre de personnes qui ont une chambre
	 */
	public int taille() {
		return attribution.size();
	}

	/**
	 * Crée une copie indépendante : modifier la copie ne modifie pas l'original.
	 *
	 * @return la copie
	 */
	public Affectation copier() {
		Affectation copie = new Affectation();
		copie.attribution.putAll(this.attribution);
		return copie;
	}

	/**
	 * @return une vue non modifiable de l'attribution, dans l'ordre d'insertion
	 */
	public Map<Personne, Chambre> getAttribution() {
		return Collections.unmodifiableMap(attribution);
	}

	@Override
	public int hashCode() {
		return attribution.hashCode();
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null || getClass() != obj.getClass())
			return false;
		return attribution.equals(((Affectation) obj).attribution);
	}

	/**
	 * @return l'affectation au format "personne:chambre", une personne par ligne
	 */
	@Override
	public String toString() {
		StringBuilder sb = new StringBuilder();
		for (Map.Entry<Personne, Chambre> e : attribution.entrySet()) {
			sb.append(e.getKey()).append(":").append(e.getValue()).append("\n");
		}
		return sb.toString();
	}
}