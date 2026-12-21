package voyage.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Représente une personne du groupe : son nom, ses préférences sur les chambres
 * (liste ordonnée, la première est la préférée) et l'ensemble des personnes qu'elle n'aime pas.
 * <p>
 * Le nom identifie la personne : deux personnes de même nom sont considérées comme égales.
 */
public class Personne {

	/** Nom de la personne, identifiant unique dans un groupe. */
	private final String nom;

	/** Chambres classées de la plus préférée à la moins préférée. */
	private final List<Chambre> preferences;

	/** Rang de chaque chambre dans les préférences (0 = préférée), pour un accès direct. */
	private final Map<Chambre, Integer> rangs;

	/** Personnes que cette personne n'aime pas. */
	private final Set<Personne> ennemis;

	/**
	 * Crée une personne sans préférences ni ennemis.
	 *
	 * @param nom le nom de la personne
	 * @throws IllegalArgumentException si le nom est absent ou vide
	 */
	public Personne(String nom) {
		if (nom == null || nom.isBlank())
			throw new IllegalArgumentException("Le nom d'une personne ne peut pas être vide.");
		this.nom = nom;
		this.preferences = new ArrayList<>();
		this.rangs = new HashMap<>();
		this.ennemis = new HashSet<>();
	}

	/**
	 * @return le nom de la personne
	 */
	public String getNom() {
		return nom;
	}

	/**
	 * Définit les préférences de la personne. Les anciennes préférences sont remplacées.
	 *
	 * @param liste les chambres, de la plus préférée à la moins préférée
	 */
	public void definirPreferences(List<Chambre> liste) {
		this.preferences.clear();
		this.preferences.addAll(liste);
		this.rangs.clear();
		for (int i = 0; i < preferences.size(); i++)
			this.rangs.putIfAbsent(preferences.get(i), i);
	}

	/**
	 * @return une vue non modifiable des préférences, de la plus à la moins préférée
	 */
	public List<Chambre> getPreferencesOrdonnees() {
		return Collections.unmodifiableList(preferences);
	}

	/**
	 * Indique si la personne a classé toutes les chambres.
	 *
	 * @param n le nombre total de chambres
	 * @return vrai si la liste de préférences contient exactement n chambres
	 */
	public boolean aPreferencesCompletes(int n) {
		return preferences.size() == n;
	}

	/**
	 * Donne la position d'une chambre dans les préférences.
	 *
	 * @param chambre la chambre à chercher
	 * @return 0 pour la chambre préférée, 1 pour la suivante, etc. ; -1 si elle est absente
	 */
	public int rang(Chambre chambre) {
		Integer rang = rangs.get(chambre);
		return rang == null ? -1 : rang;
	}

	/**
	 * Dit si la personne préfère strictement la chambre x à la chambre y.
	 *
	 * @param x première chambre
	 * @param y seconde chambre
	 * @return vrai si x est mieux classée que y
	 */
	public boolean prefere(Chambre x, Chambre y) {
		return rang(x) < rang(y);
	}

	/**
	 * Ajoute une personne à l'ensemble de celles que cette personne n'aime pas.
	 * La symétrie de la relation est assurée par {@link Groupe#ajouterRelation(String, String)}.
	 *
	 * @param p la personne non appréciée
	 * @throws IllegalArgumentException si p est cette personne elle-même
	 */
	public void ajouterEnnemi(Personne p) {
		if (this.equals(p))
			throw new IllegalArgumentException("Une personne ne peut pas être son propre ennemi.");
		ennemis.add(p);
	}

	/**
	 * Indique si la personne n'aime pas la personne donnée.
	 *
	 * @param p la personne testée
	 * @return vrai si p fait partie de ses ennemis
	 */
	public boolean aPourEnnemi(Personne p) {
		return ennemis.contains(p);
	}

	/**
	 * @return une vue non modifiable des personnes qu'elle n'aime pas
	 */
	public Set<Personne> getEnnemis() {
		return Collections.unmodifiableSet(ennemis);
	}

	@Override
	public int hashCode() {
		return nom.hashCode();
	}

	@Override
	public boolean equals(Object o) {
		if (this == o)
			return true;
		if (o == null || getClass() != o.getClass())
			return false;
		Personne autre = (Personne) o;
		return nom.equals(autre.nom);
	}

	@Override
	public String toString() {
		return nom;
	}
}